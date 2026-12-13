USE OnlineExamDB;
GO
SET NOCOUNT ON;
PRINT '=========================================================';
PRINT ' PHASE 4 - DATA INTEGRITY AND TRANSACTION HANDLING';
PRINT '=========================================================';
PRINT '';

/* ---------- SETUP: temporary test student ---------- */
DELETE FROM Students WHERE Email = 'phase4.test@mail.com';
INSERT INTO Students (FullName, Email, Password, Phone, DOB)
VALUES ('Phase4 Test', 'phase4.test@mail.com', 'test123', '9999999999', '2000-01-01');
PRINT 'Setup: temporary test student created.';
GO

/* ---------- 1. COMMIT ---------- */
PRINT '';
PRINT '--- 1. COMMIT: changes become permanent ---';
DECLARE @sid INT = (SELECT StudentID FROM Students WHERE Email = 'phase4.test@mail.com');
BEGIN TRANSACTION;
    INSERT INTO Student_Exams (StudentID, ExamID, Status) VALUES (@sid, 1, 'Registered');
    PRINT 'Inside transaction: registered for Exam 1';
COMMIT TRANSACTION;
PRINT 'COMMIT done. Registrations now saved:';
SELECT StudentID, ExamID, Status FROM Student_Exams WHERE StudentID = @sid;
GO

/* ---------- 2. ROLLBACK ---------- */
PRINT '';
PRINT '--- 2. ROLLBACK: changes are undone ---';
DECLARE @sid INT = (SELECT StudentID FROM Students WHERE Email = 'phase4.test@mail.com');
BEGIN TRANSACTION;
    INSERT INTO Student_Exams (StudentID, ExamID, Status) VALUES (@sid, 2, 'Registered');
    PRINT 'Inside transaction (Exam 2 visible):';
    SELECT StudentID, ExamID FROM Student_Exams WHERE StudentID = @sid;
ROLLBACK TRANSACTION;
PRINT 'After ROLLBACK (Exam 2 is gone, only Exam 1 remains):';
SELECT StudentID, ExamID FROM Student_Exams WHERE StudentID = @sid;
GO

/* ---------- 3. SAVEPOINT ---------- */
PRINT '';
PRINT '--- 3. SAVEPOINT: partial rollback inside one transaction ---';
DECLARE @sid INT = (SELECT StudentID FROM Students WHERE Email = 'phase4.test@mail.com');
BEGIN TRANSACTION;
    INSERT INTO Student_Exams (StudentID, ExamID, Status) VALUES (@sid, 2, 'Registered');
    PRINT 'Registered for Exam 2';
    SAVE TRANSACTION AfterExam2;
    PRINT 'Savepoint AfterExam2 created';
    INSERT INTO Student_Exams (StudentID, ExamID, Status) VALUES (@sid, 3, 'Registered');
    PRINT 'Registered for Exam 3 (mistake!)';
    ROLLBACK TRANSACTION AfterExam2;
    PRINT 'Rolled back to savepoint: Exam 3 undone, Exam 2 kept';
COMMIT TRANSACTION;
PRINT 'After COMMIT (expect Exams 1 and 2 only):';
SELECT StudentID, ExamID FROM Student_Exams WHERE StudentID = @sid ORDER BY ExamID;
GO

/* ---------- 4. ATOMICITY (all or nothing) ---------- */
PRINT '';
PRINT '--- 4. ATOMICITY: second step fails, so the first step is undone too ---';
DECLARE @sid INT = (SELECT StudentID FROM Students WHERE Email = 'phase4.test@mail.com');
SET XACT_ABORT ON;
BEGIN TRY
    BEGIN TRANSACTION;
        INSERT INTO Results (StudentID, ExamID, MarksObtained, Grade, SubmittedOn)
        VALUES (@sid, 1, 5, 'F', GETDATE());
        PRINT 'Step 1 OK: result for Exam 1 inserted';
        INSERT INTO Results (StudentID, ExamID, MarksObtained, Grade, SubmittedOn)
        VALUES (@sid, 2, -5, 'F', GETDATE());   -- violates CHECK (marks >= 0)
        PRINT 'Step 2 OK';
    COMMIT TRANSACTION;
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
    PRINT 'Step 2 FAILED: ' + ERROR_MESSAGE();
    PRINT 'Whole transaction ROLLED BACK.';
END CATCH;
SET XACT_ABORT OFF;
PRINT 'Results for the test student (expect 0 rows - Step 1 was undone too):';
SELECT COUNT(*) AS ResultRows FROM Results WHERE StudentID = @sid;
GO

/* ---------- 5. INTEGRITY CONSTRAINTS ---------- */
PRINT '';
PRINT '--- 5. INTEGRITY CONSTRAINTS: bad data is rejected ---';
GO
PRINT '5.1 UNIQUE (duplicate email):';
BEGIN TRY
    INSERT INTO Students (FullName, Email, Password, Phone, DOB)
    VALUES ('Duplicate', 'aarav.sharma@mail.com', 'x', '1', '2000-01-01');
    PRINT 'NOT BLOCKED (unexpected)';
END TRY
BEGIN CATCH
    PRINT 'BLOCKED: ' + ERROR_MESSAGE();
END CATCH;
GO
PRINT '5.2 FOREIGN KEY (student 9999 does not exist):';
BEGIN TRY
    INSERT INTO Student_Exams (StudentID, ExamID, Status) VALUES (9999, 1, 'Registered');
    PRINT 'NOT BLOCKED (unexpected)';
END TRY
BEGIN CATCH
    PRINT 'BLOCKED: ' + ERROR_MESSAGE();
END CATCH;
GO
PRINT '5.3 UNIQUE (same student registered twice for the same exam):';
BEGIN TRY
    DECLARE @sid INT = (SELECT StudentID FROM Students WHERE Email = 'phase4.test@mail.com');
    INSERT INTO Student_Exams (StudentID, ExamID, Status) VALUES (@sid, 1, 'Registered');
    PRINT 'NOT BLOCKED (unexpected)';
END TRY
BEGIN CATCH
    PRINT 'BLOCKED: ' + ERROR_MESSAGE();
END CATCH;
GO
PRINT '5.4 CHECK (invalid status value):';
BEGIN TRY
    DECLARE @sid INT = (SELECT StudentID FROM Students WHERE Email = 'phase4.test@mail.com');
    UPDATE Student_Exams SET Status = 'Cheating' WHERE StudentID = @sid AND ExamID = 1;
    PRINT 'NOT BLOCKED (unexpected)';
END TRY
BEGIN CATCH
    PRINT 'BLOCKED: ' + ERROR_MESSAGE();
END CATCH;
GO
PRINT '5.5 CHECK (passing marks greater than total marks):';
BEGIN TRY
    UPDATE Exams SET PassingMarks = TotalMarks + 1 WHERE ExamID = 1;
    PRINT 'NOT BLOCKED (unexpected)';
END TRY
BEGIN CATCH
    PRINT 'BLOCKED: ' + ERROR_MESSAGE();
END CATCH;
GO
PRINT '5.6 TRIGGER (result for an exam the student never registered for):';
BEGIN TRY
    DECLARE @sid INT = (SELECT StudentID FROM Students WHERE Email = 'phase4.test@mail.com');
    INSERT INTO Results (StudentID, ExamID, MarksObtained, Grade, SubmittedOn)
    VALUES (@sid, 3, 10, 'F', GETDATE());
    PRINT 'NOT BLOCKED (unexpected)';
END TRY
BEGIN CATCH
    PRINT 'BLOCKED: ' + ERROR_MESSAGE();
END CATCH;
GO

/* ---------- 6. CONCURRENCY (conceptual) ---------- */
PRINT '';
PRINT '--- 6. CONCURRENCY ISSUES (conceptual) ---';
PRINT 'Lost update   : two users read the same value, both change it, the last write overwrites the first.';
PRINT 'Dirty read    : T2 reads data that T1 changed but has not committed; T1 then rolls back.';
PRINT 'Non-repeatable: T1 reads a row twice; T2 changes it in between, so T1 gets two different values.';
PRINT 'Phantom read  : T1 runs the same query twice; T2 inserts a matching row in between.';
PRINT 'Deadlock      : T1 and T2 each hold a lock the other needs; SQL Server kills one (error 1205).';
PRINT 'Solution      : locking + isolation levels. SQL Server default = READ COMMITTED.';
SELECT name AS DatabaseName, snapshot_isolation_state_desc AS SnapshotIsolation,
       is_read_committed_snapshot_on AS ReadCommittedSnapshot
FROM sys.databases WHERE name = 'OnlineExamDB';
GO

/* ---------- 7. VALIDATE THE FINAL DATASET ---------- */
PRINT '';
PRINT '--- 7. VALIDATION ---';
PRINT 'Orphan checks (every count should be 0):';
SELECT 'Registrations with no student' AS CheckName, COUNT(*) AS Problems
FROM Student_Exams se WHERE NOT EXISTS (SELECT 1 FROM Students s WHERE s.StudentID = se.StudentID)
UNION ALL
SELECT 'Registrations with no exam', COUNT(*)
FROM Student_Exams se WHERE NOT EXISTS (SELECT 1 FROM Exams e WHERE e.ExamID = se.ExamID)
UNION ALL
SELECT 'Results with no registration', COUNT(*)
FROM Results r WHERE NOT EXISTS (SELECT 1 FROM Student_Exams se WHERE se.StudentID = r.StudentID AND se.ExamID = r.ExamID)
UNION ALL
SELECT 'Questions with no exam', COUNT(*)
FROM Questions q WHERE NOT EXISTS (SELECT 1 FROM Exams e WHERE e.ExamID = q.ExamID)
UNION ALL
SELECT 'Negative marks', COUNT(*) FROM Results WHERE MarksObtained < 0
UNION ALL
SELECT 'Marks above exam total', COUNT(*)
FROM Results r JOIN Exams e ON e.ExamID = r.ExamID WHERE r.MarksObtained > e.TotalMarks;
GO

PRINT 'Cleanup: removing the temporary test student (cascades to its registrations).';
DELETE FROM Students WHERE Email = 'phase4.test@mail.com';
GO
PRINT 'Final row counts (back to the original dataset):';
SELECT 'Students' AS TableName, COUNT(*) AS Rows FROM Students
UNION ALL SELECT 'Exams', COUNT(*) FROM Exams
UNION ALL SELECT 'Questions', COUNT(*) FROM Questions
UNION ALL SELECT 'Student_Exams', COUNT(*) FROM Student_Exams
UNION ALL SELECT 'Results', COUNT(*) FROM Results;
GO
PRINT '';
PRINT 'PHASE 4 COMPLETE.';
GO