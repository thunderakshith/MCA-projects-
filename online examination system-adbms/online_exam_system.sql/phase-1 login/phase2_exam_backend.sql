/* ============================================================
   PHASE 2 ADD-ON: EXAM-TAKING MODULE
   Run this AFTER phase1_login_backend.sql
   ============================================================
   Adds:
     1. AnswerTableType      - table type used to pass a student's
                                answers into a stored procedure in
                                one call (table-valued parameter)
     2. StudentAnswers table - stores each answer + whether it was correct
     3. sp_GetAvailableExams - exams a student can see, with their
                                registration status
     4. sp_GetExamQuestions  - questions for an exam (never exposes
                                the correct answer to the client)
     5. sp_SubmitExamAttempt - grades the attempt, stores the result,
                                all inside one transaction
     6. sp_GetStudentDashboard - a student's full result history
   ============================================================ */

USE OnlineExamDB;
GO

-- ============================================================
-- 1. TABLE TYPE (table-valued parameter)
-- ============================================================
IF TYPE_ID('AnswerTableType') IS NOT NULL
    DROP TYPE AnswerTableType;
GO

CREATE TYPE AnswerTableType AS TABLE (
    QuestionID     INT NOT NULL,
    SelectedOption CHAR(1) NOT NULL
);
GO

-- ============================================================
-- 2. STUDENT ANSWERS TABLE
-- ============================================================
IF OBJECT_ID('StudentAnswers', 'U') IS NOT NULL
    DROP TABLE StudentAnswers;
GO

CREATE TABLE StudentAnswers (
    AnswerID       INT IDENTITY(1,1) PRIMARY KEY,
    StudentID      INT NOT NULL,
    ExamID         INT NOT NULL,
    QuestionID     INT NOT NULL,
    SelectedOption CHAR(1) NOT NULL,
    IsCorrect      BIT NOT NULL,
    AnsweredOn     DATETIME NOT NULL DEFAULT GETDATE(),
    CONSTRAINT FK_StudentAnswers_Students FOREIGN KEY (StudentID) REFERENCES Students(StudentID),
    CONSTRAINT FK_StudentAnswers_Exams FOREIGN KEY (ExamID) REFERENCES Exams(ExamID),
    CONSTRAINT FK_StudentAnswers_Questions FOREIGN KEY (QuestionID) REFERENCES Questions(QuestionID)
);
GO

-- ============================================================
-- 3. GET AVAILABLE EXAMS (with this student's registration status)
-- ============================================================
IF OBJECT_ID('sp_GetAvailableExams', 'P') IS NOT NULL
    DROP PROCEDURE sp_GetAvailableExams;
GO

CREATE PROCEDURE sp_GetAvailableExams
    @StudentID INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT
        e.ExamID,
        e.Title,
        e.Subject,
        e.DurationMinutes,
        e.TotalMarks,
        e.ExamDate,
        se.Status AS RegistrationStatus   -- NULL if the student hasn't registered yet
    FROM Exams e
    LEFT JOIN Student_Exams se
        ON se.ExamID = e.ExamID AND se.StudentID = @StudentID
    ORDER BY e.ExamDate;
END;
GO

-- ============================================================
-- 4. GET EXAM QUESTIONS (never returns CorrectOption)
-- ============================================================
IF OBJECT_ID('sp_GetExamQuestions', 'P') IS NOT NULL
    DROP PROCEDURE sp_GetExamQuestions;
GO

CREATE PROCEDURE sp_GetExamQuestions
    @ExamID INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT QuestionID, QuestionText, OptionA, OptionB, OptionC, OptionD, Marks
    FROM Questions
    WHERE ExamID = @ExamID
    ORDER BY QuestionID;
END;
GO

-- ============================================================
-- 5. SUBMIT EXAM ATTEMPT (auto-grade + store, in one transaction)
-- ============================================================
IF OBJECT_ID('sp_SubmitExamAttempt', 'P') IS NOT NULL
    DROP PROCEDURE sp_SubmitExamAttempt;
GO

CREATE PROCEDURE sp_SubmitExamAttempt
    @StudentID INT,
    @ExamID    INT,
    @Answers   AnswerTableType READONLY
AS
BEGIN
    SET NOCOUNT ON;

    DECLARE @TotalMarks INT, @PassingMarks INT, @MarksObtained INT, @Grade VARCHAR(2);

    BEGIN TRY
        BEGIN TRANSACTION;

        -- must be registered, and not already completed
        IF NOT EXISTS (
            SELECT 1 FROM Student_Exams
            WHERE StudentID = @StudentID AND ExamID = @ExamID AND Status = 'Registered'
        )
        BEGIN
            RAISERROR('Student is not registered for this exam, or has already completed it.', 16, 1);
            ROLLBACK TRANSACTION;
            RETURN;
        END

        SELECT @TotalMarks = TotalMarks, @PassingMarks = PassingMarks
        FROM Exams WHERE ExamID = @ExamID;

        -- store every answer, marking each correct/incorrect
        INSERT INTO StudentAnswers (StudentID, ExamID, QuestionID, SelectedOption, IsCorrect)
        SELECT
            @StudentID,
            @ExamID,
            a.QuestionID,
            a.SelectedOption,
            CASE WHEN q.CorrectOption = a.SelectedOption THEN 1 ELSE 0 END
        FROM @Answers a
        JOIN Questions q ON q.QuestionID = a.QuestionID AND q.ExamID = @ExamID;

        -- total marks earned = sum of Marks for every correctly-answered question
        SELECT @MarksObtained = ISNULL(SUM(q.Marks), 0)
        FROM @Answers a
        JOIN Questions q ON q.QuestionID = a.QuestionID AND q.ExamID = @ExamID
        WHERE q.CorrectOption = a.SelectedOption;

        SET @Grade = CASE
            WHEN @MarksObtained >= 0.9 * @TotalMarks THEN 'A+'
            WHEN @MarksObtained >= 0.75 * @TotalMarks THEN 'A'
            WHEN @MarksObtained >= 0.6 * @TotalMarks THEN 'B'
            WHEN @MarksObtained >= @PassingMarks THEN 'C'
            ELSE 'F'
        END;

        INSERT INTO Results (StudentID, ExamID, MarksObtained, Grade)
        VALUES (@StudentID, @ExamID, @MarksObtained, @Grade);

        UPDATE Student_Exams
        SET Status = 'Completed'
        WHERE StudentID = @StudentID AND ExamID = @ExamID;

        COMMIT TRANSACTION;

        SELECT
            @MarksObtained AS MarksObtained,
            @TotalMarks    AS TotalMarks,
            @Grade         AS Grade,
            CASE WHEN @MarksObtained >= @PassingMarks THEN 'Pass' ELSE 'Fail' END AS Result;
    END TRY
    BEGIN CATCH
        ROLLBACK TRANSACTION;
        THROW;
    END CATCH
END;
GO

-- ============================================================
-- 6. STUDENT DASHBOARD (full result history)
-- ============================================================
IF OBJECT_ID('sp_GetStudentDashboard', 'P') IS NOT NULL
    DROP PROCEDURE sp_GetStudentDashboard;
GO

CREATE PROCEDURE sp_GetStudentDashboard
    @StudentID INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT ExamTitle, Subject, TotalMarks, PassingMarks, MarksObtained, Grade, Result, SubmittedOn
    FROM vw_StudentResults
    WHERE StudentID = @StudentID
    ORDER BY SubmittedOn DESC;
END;
GO

-- ============================================================
-- 7. DEMO / TEST QUERIES
-- ============================================================

EXEC sp_GetAvailableExams @StudentID = 2;

EXEC sp_GetExamQuestions @ExamID = 2;