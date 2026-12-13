/* ============================================================
   PHASE 3 - DATA QUERYING AND ANALYTICAL OPERATIONS
   Joins | Nested subqueries | Views | Query execution | Functions/Procedures
   ============================================================ */
USE OnlineExamDB;
GO

/* ===================== 1. JOINS ===================== */
PRINT '--- 1.1 INNER JOIN: results with student and exam names ---';
SELECT s.StudentID, s.FullName, e.Title AS Exam, r.MarksObtained, e.TotalMarks, r.Grade
FROM Results r
JOIN Students s ON r.StudentID = s.StudentID
JOIN Exams e    ON r.ExamID    = e.ExamID
ORDER BY e.Title, r.MarksObtained DESC;
GO

PRINT '--- 1.2 LEFT JOIN: every student, even those with no results ---';
SELECT s.StudentID, s.FullName,
       COUNT(r.ResultID) AS ExamsTaken,
       ISNULL(AVG(r.MarksObtained * 1.0), 0) AS AvgMarks
FROM Students s
LEFT JOIN Results r ON s.StudentID = r.StudentID
GROUP BY s.StudentID, s.FullName
ORDER BY ExamsTaken DESC;
GO

PRINT '--- 1.3 RIGHT JOIN: every exam, even those with no results ---';
SELECT e.ExamID, e.Title, COUNT(r.ResultID) AS ResultsRecorded
FROM Results r
RIGHT JOIN Exams e ON r.ExamID = e.ExamID
GROUP BY e.ExamID, e.Title
ORDER BY e.ExamID;
GO

PRINT '--- 1.4 Registered but not yet attempted (LEFT JOIN + IS NULL) ---';
SELECT s.FullName, e.Title, se.Status
FROM Student_Exams se
JOIN Students s ON se.StudentID = s.StudentID
JOIN Exams e    ON se.ExamID    = e.ExamID
LEFT JOIN Results r ON r.StudentID = se.StudentID AND r.ExamID = se.ExamID
WHERE r.ResultID IS NULL;
GO

PRINT '--- 1.5 SELF JOIN: pairs of students registered for the same exam ---';
SELECT a.ExamID, s1.FullName AS StudentA, s2.FullName AS StudentB
FROM Student_Exams a
JOIN Student_Exams b ON a.ExamID = b.ExamID AND a.StudentID < b.StudentID
JOIN Students s1 ON s1.StudentID = a.StudentID
JOIN Students s2 ON s2.StudentID = b.StudentID
ORDER BY a.ExamID;
GO

/* ===================== 2. NESTED SUBQUERIES ===================== */
PRINT '--- 2.1 Scalar subquery: results above the overall average ---';
SELECT s.FullName, r.ExamID, r.MarksObtained
FROM Results r
JOIN Students s ON s.StudentID = r.StudentID
WHERE r.MarksObtained > (SELECT AVG(MarksObtained * 1.0) FROM Results);
GO

PRINT '--- 2.2 Correlated subquery: above the average of their own exam ---';
SELECT s.FullName, r.ExamID, r.MarksObtained
FROM Results r
JOIN Students s ON s.StudentID = r.StudentID
WHERE r.MarksObtained > (SELECT AVG(r2.MarksObtained * 1.0)
                         FROM Results r2 WHERE r2.ExamID = r.ExamID);
-- May return no rows if each exam has only one result.
GO

PRINT '--- 2.3 IN: students registered for at least one exam ---';
SELECT StudentID, FullName FROM Students
WHERE StudentID IN (SELECT StudentID FROM Student_Exams);
GO

PRINT '--- 2.4 NOT EXISTS: students never registered for any exam ---';
SELECT s.StudentID, s.FullName FROM Students s
WHERE NOT EXISTS (SELECT 1 FROM Student_Exams se WHERE se.StudentID = s.StudentID);
GO

PRINT '--- 2.5 EXISTS: exams that have questions loaded ---';
SELECT e.ExamID, e.Title FROM Exams e
WHERE EXISTS (SELECT 1 FROM Questions q WHERE q.ExamID = e.ExamID);
GO

PRINT '--- 2.6 Derived table: top score per exam ---';
SELECT e.Title, t.TopMarks
FROM Exams e
JOIN (SELECT ExamID, MAX(MarksObtained) AS TopMarks
      FROM Results GROUP BY ExamID) t ON t.ExamID = e.ExamID;
GO

PRINT '--- 2.7 Subquery in SELECT list: registrations per student ---';
SELECT s.FullName,
       (SELECT COUNT(*) FROM Student_Exams se WHERE se.StudentID = s.StudentID) AS Registrations
FROM Students s;
GO

/* ===================== 3. VIEWS ===================== */
CREATE OR ALTER VIEW vw_ExamPerformance AS
SELECT e.ExamID, e.Title, e.Subject, e.TotalMarks, e.PassingMarks,
       (SELECT COUNT(*) FROM Student_Exams se WHERE se.ExamID = e.ExamID) AS Registered,
       COUNT(r.ResultID)                                  AS Attempted,
       ISNULL(AVG(r.MarksObtained * 1.0), 0)              AS AvgMarks,
       ISNULL(MAX(r.MarksObtained), 0)                    AS HighestMarks,
       ISNULL(MIN(r.MarksObtained), 0)                    AS LowestMarks,
       SUM(CASE WHEN r.MarksObtained >= e.PassingMarks THEN 1 ELSE 0 END) AS Passed
FROM Exams e
LEFT JOIN Results r ON r.ExamID = e.ExamID
GROUP BY e.ExamID, e.Title, e.Subject, e.TotalMarks, e.PassingMarks;
GO

CREATE OR ALTER VIEW vw_StudentRegistrationDetails AS
SELECT s.StudentID, s.FullName, s.Email, e.ExamID, e.Title, e.ExamDate, se.Status
FROM Student_Exams se
JOIN Students s ON s.StudentID = se.StudentID
JOIN Exams e    ON e.ExamID    = se.ExamID;
GO

PRINT '--- 3.1 Query the views ---';
SELECT * FROM vw_ExamPerformance;
SELECT * FROM vw_StudentRegistrationDetails WHERE Status = 'Registered';
GO

PRINT '--- 3.2 View definition stored in the database ---';
EXEC sp_helptext 'vw_ExamPerformance';
GO

/* ===================== 4. QUERY EXECUTION BEHAVIOUR ===================== */
PRINT '--- 4.0 Build a 50,000-row test table ---';
IF OBJECT_ID('dbo.QueryDemoLog') IS NOT NULL DROP TABLE dbo.QueryDemoLog;
CREATE TABLE dbo.QueryDemoLog (
    LogID      INT IDENTITY(1,1) PRIMARY KEY,
    StudentID  INT,
    ExamID     INT,
    ActionType VARCHAR(20),
    LoggedOn   DATETIME
);
GO
INSERT INTO dbo.QueryDemoLog (StudentID, ExamID, ActionType, LoggedOn)
SELECT TOP (50000)
       ABS(CHECKSUM(NEWID())) % 5 + 1,
       ABS(CHECKSUM(NEWID())) % 3 + 1,
       CHOOSE(ABS(CHECKSUM(NEWID())) % 4 + 1, 'LOGIN', 'START', 'SUBMIT', 'LOGOUT'),
       DATEADD(MINUTE, -(ABS(CHECKSUM(NEWID())) % 100000), GETDATE())
FROM sys.all_objects a CROSS JOIN sys.all_objects b;
GO
SELECT COUNT(*) AS RowsInTestTable FROM dbo.QueryDemoLog;
GO

PRINT '--- 4.1 BEFORE index: look at "logical reads" in the messages ---';
SET STATISTICS IO ON;
SET STATISTICS TIME ON;
GO
SELECT COUNT(*) AS Submits_Student3
FROM dbo.QueryDemoLog WHERE StudentID = 3 AND ActionType = 'SUBMIT';
GO

PRINT '--- 4.2 Execution plan BEFORE index (expect a table/clustered index SCAN) ---';
SET SHOWPLAN_TEXT ON;
GO
SELECT COUNT(*) FROM dbo.QueryDemoLog WHERE StudentID = 3 AND ActionType = 'SUBMIT';
GO
SET SHOWPLAN_TEXT OFF;
GO

PRINT '--- 4.3 Create the index ---';
CREATE NONCLUSTERED INDEX IX_QueryDemoLog_Student_Action
ON dbo.QueryDemoLog (StudentID, ActionType);
GO

PRINT '--- 4.4 AFTER index: logical reads should drop sharply ---';
SELECT COUNT(*) AS Submits_Student3
FROM dbo.QueryDemoLog WHERE StudentID = 3 AND ActionType = 'SUBMIT';
GO

PRINT '--- 4.5 Execution plan AFTER index (expect an index SEEK) ---';
SET SHOWPLAN_TEXT ON;
GO
SELECT COUNT(*) FROM dbo.QueryDemoLog WHERE StudentID = 3 AND ActionType = 'SUBMIT';
GO
SET SHOWPLAN_TEXT OFF;
GO
SET STATISTICS IO OFF;
SET STATISTICS TIME OFF;
GO

/* ===================== 5. FUNCTIONS AND PROCEDURES ===================== */
CREATE OR ALTER FUNCTION dbo.fn_PercentageScore (@Marks DECIMAL(10,2), @Total DECIMAL(10,2))
RETURNS DECIMAL(5,2)
AS
BEGIN
    RETURN CASE WHEN @Total IS NULL OR @Total = 0 THEN 0
                ELSE ROUND(@Marks * 100.0 / @Total, 2) END;
END;
GO

CREATE OR ALTER PROCEDURE sp_StudentReport
    @StudentID INT
AS
BEGIN
    SET NOCOUNT ON;
    IF NOT EXISTS (SELECT 1 FROM Students WHERE StudentID = @StudentID)
    BEGIN
        RAISERROR('Student %d does not exist.', 16, 1, @StudentID);
        RETURN;
    END;

    SELECT s.FullName, e.Title AS Exam, r.MarksObtained, e.TotalMarks,
           dbo.fn_PercentageScore(r.MarksObtained, e.TotalMarks) AS Percentage,
           r.Grade, r.SubmittedOn
    FROM Results r
    JOIN Students s ON s.StudentID = r.StudentID
    JOIN Exams e    ON e.ExamID    = r.ExamID
    WHERE r.StudentID = @StudentID
    ORDER BY r.SubmittedOn;
END;
GO

CREATE OR ALTER PROCEDURE sp_TopScorers
    @ExamID INT,
    @TopN   INT = 3
AS
BEGIN
    SET NOCOUNT ON;
    SELECT TOP (@TopN) s.FullName, r.MarksObtained,
           dbo.fn_PercentageScore(r.MarksObtained, e.TotalMarks) AS Percentage, r.Grade
    FROM Results r
    JOIN Students s ON s.StudentID = r.StudentID
    JOIN Exams e    ON e.ExamID    = r.ExamID
    WHERE r.ExamID = @ExamID
    ORDER BY r.MarksObtained DESC;
END;
GO

CREATE OR ALTER PROCEDURE sp_GetExamStats
    @ExamID    INT,
    @AvgMarks  DECIMAL(10,2) OUTPUT,
    @PassCount INT           OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT @AvgMarks  = ISNULL(AVG(r.MarksObtained * 1.0), 0),
           @PassCount = ISNULL(SUM(CASE WHEN r.MarksObtained >= e.PassingMarks THEN 1 ELSE 0 END), 0)
    FROM Exams e
    LEFT JOIN Results r ON r.ExamID = e.ExamID
    WHERE e.ExamID = @ExamID;
END;
GO

PRINT '--- 5.1 Function used inside a query ---';
SELECT r.ResultID, r.MarksObtained, e.TotalMarks,
       dbo.fn_PercentageScore(r.MarksObtained, e.TotalMarks) AS Percentage
FROM Results r JOIN Exams e ON e.ExamID = r.ExamID;
GO

PRINT '--- 5.2 Procedure with a parameter ---';
EXEC sp_StudentReport @StudentID = 1;
GO

PRINT '--- 5.3 Procedure with default parameter ---';
EXEC sp_TopScorers @ExamID = 1;
GO

PRINT '--- 5.4 Procedure with OUTPUT parameters ---';
DECLARE @a DECIMAL(10,2), @p INT;
EXEC sp_GetExamStats @ExamID = 1, @AvgMarks = @a OUTPUT, @PassCount = @p OUTPUT;
SELECT @a AS AverageMarks, @p AS StudentsPassed;
GO

PRINT '--- 5.5 Error handling: a student that does not exist ---';
EXEC sp_StudentReport @StudentID = 999;
GO