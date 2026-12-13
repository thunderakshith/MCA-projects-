/* ============================================================
   ONLINE EXAMINATION SYSTEM - SQL SERVER (T-SQL)
   DBMS Mini Project
   ============================================================
   Sections:
     1. Database & Table creation (with constraints)
     2. Sample data
     3. View
     4. Stored Procedures
     5. Trigger
     6. Sample queries for testing / demo
   ============================================================ */

-- ============================================================
-- 1. DATABASE
-- ============================================================
IF DB_ID('OnlineExamDB') IS NOT NULL
    DROP DATABASE OnlineExamDB;
GO

CREATE DATABASE OnlineExamDB;
GO

USE OnlineExamDB;
GO

-- ============================================================
-- 2. TABLES
-- ============================================================

-- 2.1 Students
CREATE TABLE Students (
    StudentID     INT IDENTITY(1,1) PRIMARY KEY,
    FullName      VARCHAR(100)  NOT NULL,
    Email         VARCHAR(100)  NOT NULL UNIQUE,
    Password      VARCHAR(100)  NOT NULL,
    Phone         VARCHAR(15)   NULL,
    DOB           DATE          NULL,
    RegisteredOn  DATETIME      NOT NULL DEFAULT GETDATE()
);
GO

-- 2.2 Exams
CREATE TABLE Exams (
    ExamID           INT IDENTITY(1,1) PRIMARY KEY,
    Title            VARCHAR(150) NOT NULL,
    Subject          VARCHAR(100) NOT NULL,
    DurationMinutes  INT          NOT NULL CHECK (DurationMinutes > 0),
    TotalMarks       INT          NOT NULL CHECK (TotalMarks > 0),
    PassingMarks     INT          NOT NULL CHECK (PassingMarks >= 0),
    ExamDate         DATE         NOT NULL,
    CreatedOn        DATETIME     NOT NULL DEFAULT GETDATE(),
    CONSTRAINT CHK_PassingMarks CHECK (PassingMarks <= TotalMarks)
);
GO

-- 2.3 Questions (each belongs to one exam)
CREATE TABLE Questions (
    QuestionID     INT IDENTITY(1,1) PRIMARY KEY,
    ExamID         INT NOT NULL,
    QuestionText   VARCHAR(500) NOT NULL,
    OptionA        VARCHAR(200) NOT NULL,
    OptionB        VARCHAR(200) NOT NULL,
    OptionC        VARCHAR(200) NOT NULL,
    OptionD        VARCHAR(200) NOT NULL,
    CorrectOption  CHAR(1) NOT NULL CHECK (CorrectOption IN ('A','B','C','D')),
    Marks          INT NOT NULL DEFAULT 1 CHECK (Marks > 0),
    CONSTRAINT FK_Questions_Exams FOREIGN KEY (ExamID)
        REFERENCES Exams(ExamID) ON DELETE CASCADE
);
GO

-- 2.4 Student_Exams (registration / attempt tracking - resolves M:N between Students & Exams)
CREATE TABLE Student_Exams (
    RegistrationID INT IDENTITY(1,1) PRIMARY KEY,
    StudentID      INT NOT NULL,
    ExamID         INT NOT NULL,
    RegisteredOn   DATETIME NOT NULL DEFAULT GETDATE(),
    Status         VARCHAR(20) NOT NULL DEFAULT 'Registered'
                   CHECK (Status IN ('Registered','Completed','Absent')),
    CONSTRAINT FK_SE_Students FOREIGN KEY (StudentID)
        REFERENCES Students(StudentID) ON DELETE CASCADE,
    CONSTRAINT FK_SE_Exams FOREIGN KEY (ExamID)
        REFERENCES Exams(ExamID) ON DELETE CASCADE,
    CONSTRAINT UQ_Student_Exam UNIQUE (StudentID, ExamID)   -- a student registers for a given exam only once
);
GO

-- 2.5 Results
CREATE TABLE Results (
    ResultID       INT IDENTITY(1,1) PRIMARY KEY,
    StudentID      INT NOT NULL,
    ExamID         INT NOT NULL,
    MarksObtained  INT NOT NULL CHECK (MarksObtained >= 0),
    Grade          VARCHAR(2)  NULL,
    SubmittedOn    DATETIME NOT NULL DEFAULT GETDATE(),
    CONSTRAINT FK_Results_Students FOREIGN KEY (StudentID)
        REFERENCES Students(StudentID) ON DELETE CASCADE,
    CONSTRAINT FK_Results_Exams FOREIGN KEY (ExamID)
        REFERENCES Exams(ExamID) ON DELETE CASCADE,
    CONSTRAINT UQ_Student_Result UNIQUE (StudentID, ExamID)  -- one result row per student per exam
);
GO

-- ============================================================
-- 3. SAMPLE DATA
-- ============================================================

INSERT INTO Students (FullName, Email, Password, Phone, DOB) VALUES
('Aarav Sharma',   'aarav.sharma@mail.com',   'pass123', '9876543210', '2003-05-14'),
('Diya Patel',     'diya.patel@mail.com',     'pass123', '9876543211', '2002-11-02'),
('Rohan Mehta',    'rohan.mehta@mail.com',    'pass123', '9876543212', '2003-01-22'),
('Ishita Rao',     'ishita.rao@mail.com',     'pass123', '9876543213', '2002-07-30'),
('Kabir Singh',    'kabir.singh@mail.com',    'pass123', '9876543214', '2003-09-09');
GO

INSERT INTO Exams (Title, Subject, DurationMinutes, TotalMarks, PassingMarks, ExamDate) VALUES
('DBMS Fundamentals Test',  'Database Management Systems', 60, 50, 20, '2026-08-25'),
('SQL Server Basics',       'Database Management Systems', 45, 30, 12, '2026-08-27'),
('Data Structures Quiz',    'Computer Science',             30, 20, 8,  '2026-08-30');
GO

INSERT INTO Questions (ExamID, QuestionText, OptionA, OptionB, OptionC, OptionD, CorrectOption, Marks) VALUES
(1, 'Which normal form removes transitive dependency?', '1NF', '2NF', '3NF', 'BCNF', 'C', 5),
(1, 'A primary key can contain NULL values.', 'True', 'False', 'Sometimes', 'None', 'B', 5),
(1, 'Which command removes a table structure entirely?', 'DELETE', 'TRUNCATE', 'DROP', 'REMOVE', 'C', 5),
(1, 'Which join returns unmatched rows from both tables?', 'INNER JOIN', 'LEFT JOIN', 'RIGHT JOIN', 'FULL OUTER JOIN', 'D', 5),
(2, 'Which SQL Server object auto-fires on INSERT/UPDATE/DELETE?', 'View', 'Trigger', 'Index', 'Procedure', 'B', 6),
(2, 'IDENTITY(1,1) starts numbering from ___ and increments by ___.', '0,1', '1,0', '1,1', '0,0', 'C', 6),
(3, 'Which data structure uses FIFO order?', 'Stack', 'Queue', 'Tree', 'Graph', 'B', 4),
(3, 'Time complexity of binary search is ___.', 'O(n)', 'O(n^2)', 'O(log n)', 'O(1)', 'C', 4);
GO

INSERT INTO Student_Exams (StudentID, ExamID, Status) VALUES
(1, 1, 'Registered'),
(2, 1, 'Registered'),
(3, 1, 'Registered'),
(1, 2, 'Registered'),
(4, 2, 'Registered'),
(5, 3, 'Registered');
GO

INSERT INTO Results (StudentID, ExamID, MarksObtained, Grade) VALUES
(1, 1, 45, 'A'),
(2, 1, 18, 'F'),
(3, 1, 32, 'B');
GO

-- ============================================================
-- 4. VIEW
-- ============================================================

-- vw_StudentResults: consolidated pass/fail report joining Students, Exams, Results
CREATE VIEW vw_StudentResults AS
SELECT
    r.ResultID,
    s.StudentID,
    s.FullName,
    e.ExamID,
    e.Title       AS ExamTitle,
    e.Subject,
    e.TotalMarks,
    e.PassingMarks,
    r.MarksObtained,
    r.Grade,
    CASE WHEN r.MarksObtained >= e.PassingMarks THEN 'Pass' ELSE 'Fail' END AS Result,
    r.SubmittedOn
FROM Results r
JOIN Students s ON r.StudentID = s.StudentID
JOIN Exams e    ON r.ExamID    = e.ExamID;
GO

-- ============================================================
-- 5. STORED PROCEDURES
-- ============================================================

-- 5.1 Register a student for an exam (prevents duplicate registration via UNIQUE constraint + explicit check)
CREATE PROCEDURE sp_RegisterStudentForExam
    @StudentID INT,
    @ExamID    INT
AS
BEGIN
    SET NOCOUNT ON;
    BEGIN TRY
        IF NOT EXISTS (SELECT 1 FROM Students WHERE StudentID = @StudentID)
        BEGIN
            RAISERROR('Invalid StudentID.', 16, 1);
            RETURN;
        END

        IF NOT EXISTS (SELECT 1 FROM Exams WHERE ExamID = @ExamID)
        BEGIN
            RAISERROR('Invalid ExamID.', 16, 1);
            RETURN;
        END

        IF EXISTS (SELECT 1 FROM Student_Exams WHERE StudentID = @StudentID AND ExamID = @ExamID)
        BEGIN
            RAISERROR('Student already registered for this exam.', 16, 1);
            RETURN;
        END

        INSERT INTO Student_Exams (StudentID, ExamID, Status)
        VALUES (@StudentID, @ExamID, 'Registered');

        PRINT 'Registration successful.';
    END TRY
    BEGIN CATCH
        PRINT 'Error: ' + ERROR_MESSAGE();
    END CATCH
END;
GO

-- 5.2 Submit a result and update the registration status atomically (transaction demo)
CREATE PROCEDURE sp_SubmitResult
    @StudentID     INT,
    @ExamID        INT,
    @MarksObtained INT
AS
BEGIN
    SET NOCOUNT ON;
    DECLARE @TotalMarks INT, @PassingMarks INT, @Grade VARCHAR(2);

    BEGIN TRY
        BEGIN TRANSACTION;

        SELECT @TotalMarks = TotalMarks, @PassingMarks = PassingMarks
        FROM Exams WHERE ExamID = @ExamID;

        IF @TotalMarks IS NULL
        BEGIN
            RAISERROR('Invalid ExamID.', 16, 1);
            ROLLBACK TRANSACTION;
            RETURN;
        END

        IF @MarksObtained > @TotalMarks
        BEGIN
            RAISERROR('Marks obtained cannot exceed total marks.', 16, 1);
            ROLLBACK TRANSACTION;
            RETURN;
        END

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
        PRINT 'Result submitted. Grade: ' + @Grade;
    END TRY
    BEGIN CATCH
        ROLLBACK TRANSACTION;
        PRINT 'Error: ' + ERROR_MESSAGE();
    END CATCH
END;
GO

-- 5.3 Get exam-wise performance summary
CREATE PROCEDURE sp_ExamSummary
    @ExamID INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT
        e.Title,
        COUNT(r.ResultID)                              AS StudentsAttempted,
        AVG(CAST(r.MarksObtained AS FLOAT))             AS AverageMarks,
        MAX(r.MarksObtained)                            AS HighestMarks,
        MIN(r.MarksObtained)                            AS LowestMarks,
        SUM(CASE WHEN r.MarksObtained >= e.PassingMarks THEN 1 ELSE 0 END) AS PassCount
    FROM Exams e
    LEFT JOIN Results r ON e.ExamID = r.ExamID
    WHERE e.ExamID = @ExamID
    GROUP BY e.Title;
END;
GO

-- ============================================================
-- 6. TRIGGER
-- ============================================================

-- Prevents inserting a Result for a student who never registered for that exam
CREATE TRIGGER trg_ValidateResultRegistration
ON Results
INSTEAD OF INSERT
AS
BEGIN
    SET NOCOUNT ON;

    IF EXISTS (
        SELECT 1
        FROM inserted i
        WHERE NOT EXISTS (
            SELECT 1 FROM Student_Exams se
            WHERE se.StudentID = i.StudentID AND se.ExamID = i.ExamID
        )
    )
    BEGIN
        RAISERROR('Cannot insert result: student is not registered for this exam.', 16, 1);
        RETURN;
    END

    INSERT INTO Results (StudentID, ExamID, MarksObtained, Grade, SubmittedOn)
    SELECT StudentID, ExamID, MarksObtained,
           ISNULL(Grade, 'NA'),
           ISNULL(SubmittedOn, GETDATE())
    FROM inserted;
END;
GO

-- ============================================================
-- 7. SAMPLE QUERIES FOR TESTING / DEMO
-- ============================================================

SELECT s.FullName, s.Email, se.Status, se.RegisteredOn
FROM Student_Exams se
JOIN Students s ON se.StudentID = s.StudentID
WHERE se.ExamID = 1;

SELECT * FROM vw_StudentResults ORDER BY MarksObtained DESC;

SELECT ExamID, StudentID, FullName, MarksObtained
FROM vw_StudentResults vr
WHERE MarksObtained = (
    SELECT MAX(MarksObtained) FROM Results r WHERE r.ExamID = vr.ExamID
);

SELECT s.StudentID, s.FullName
FROM Students s
WHERE s.StudentID NOT IN (SELECT DISTINCT StudentID FROM Results);

SELECT e.Title, COUNT(q.QuestionID) AS NumQuestions, SUM(q.Marks) AS QuestionMarksSum
FROM Exams e
JOIN Questions q ON e.ExamID = q.ExamID
GROUP BY e.Title;

EXEC sp_ExamSummary @ExamID = 1;