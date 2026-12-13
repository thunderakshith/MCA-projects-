/* ============================================================
   EXTRA - UNLIMITED RETAKES WITH ATTEMPT HISTORY
   Does NOT modify existing tables or sp_SubmitExamAttempt.
   Safe to run more than once.
   ============================================================ */
USE OnlineExamDB;
GO

/* 1. History table: one row per attempt */
IF OBJECT_ID('dbo.ExamAttempts') IS NULL
CREATE TABLE dbo.ExamAttempts (
    AttemptID      INT IDENTITY(1,1) PRIMARY KEY,
    StudentID      INT NOT NULL,
    ExamID         INT NOT NULL,
    AttemptNo      INT NOT NULL,
    MarksObtained  DECIMAL(8,2) NOT NULL,
    Grade          VARCHAR(10) NULL,
    SubmittedOn    DATETIME2(3) NOT NULL,
    SourceResultID INT NULL,
    CONSTRAINT FK_Attempts_Students FOREIGN KEY (StudentID) REFERENCES Students(StudentID) ON DELETE CASCADE,
    CONSTRAINT FK_Attempts_Exams    FOREIGN KEY (ExamID)    REFERENCES Exams(ExamID)       ON DELETE CASCADE,
    CONSTRAINT UQ_Attempt UNIQUE (StudentID, ExamID, AttemptNo)
);
GO

/* 2. Copies any Results row not yet archived into ExamAttempts */
CREATE OR ALTER PROCEDURE sp_SyncExamAttempts
AS
BEGIN
    SET NOCOUNT ON;
    INSERT INTO ExamAttempts (StudentID, ExamID, AttemptNo, MarksObtained, Grade, SubmittedOn, SourceResultID)
    SELECT r.StudentID, r.ExamID,
           (SELECT COUNT(*) FROM ExamAttempts a WHERE a.StudentID = r.StudentID AND a.ExamID = r.ExamID) + 1,
           r.MarksObtained, r.Grade, r.SubmittedOn, r.ResultID
    FROM Results r
    WHERE NOT EXISTS (SELECT 1 FROM ExamAttempts a WHERE a.SourceResultID = r.ResultID);
END;
GO

/* 3. Retake-capable submit: wraps the existing procedure */
CREATE OR ALTER PROCEDURE sp_SubmitExamAttemptV2
    @StudentID INT,
    @ExamID    INT,
    @Answers   AnswerTableType READONLY
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;      -- any error rolls back EVERYTHING (atomic)

    BEGIN TRANSACTION;

    EXEC sp_SyncExamAttempts;   -- archive the previous attempt first

    IF EXISTS (SELECT 1 FROM Results WHERE StudentID = @StudentID AND ExamID = @ExamID)
    BEGIN
        DELETE FROM Results        WHERE StudentID = @StudentID AND ExamID = @ExamID;
        DELETE FROM StudentAnswers WHERE StudentID = @StudentID AND ExamID = @ExamID;
        UPDATE Student_Exams SET Status = 'Registered'
        WHERE StudentID = @StudentID AND ExamID = @ExamID AND Status = 'Completed';
    END;

    -- Original procedure: validates, grades, saves answers, inserts result
    EXEC sp_SubmitExamAttempt @StudentID = @StudentID, @ExamID = @ExamID, @Answers = @Answers;

    IF @@TRANCOUNT = 0
        THROW 50001, 'Submission failed; nothing was saved.', 1;

    EXEC sp_SyncExamAttempts;   -- archive the new attempt

    COMMIT TRANSACTION;
END;
GO

/* 4. Attempt history for the dashboard */
CREATE OR ALTER PROCEDURE sp_GetAttemptHistory
    @StudentID INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT e.Title AS ExamTitle, a.AttemptNo, a.MarksObtained, e.TotalMarks, a.Grade,
           CASE WHEN a.MarksObtained >= e.PassingMarks THEN 'Pass' ELSE 'Fail' END AS Result,
           a.SubmittedOn
    FROM ExamAttempts a
    JOIN Exams e ON e.ExamID = a.ExamID
    WHERE a.StudentID = @StudentID
    ORDER BY a.SubmittedOn DESC;
END;
GO

/* 5. Archive existing results as Attempt 1 */
EXEC sp_SyncExamAttempts;
GO

PRINT 'Retake support installed. Attempts recorded so far:';
SELECT s.FullName, e.Title, a.AttemptNo, a.MarksObtained, a.Grade, a.SubmittedOn
FROM ExamAttempts a
JOIN Students s ON s.StudentID = a.StudentID
JOIN Exams e    ON e.ExamID    = a.ExamID
ORDER BY s.FullName, e.Title, a.AttemptNo;
GO