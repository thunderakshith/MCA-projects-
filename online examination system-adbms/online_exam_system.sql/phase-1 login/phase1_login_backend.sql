USE OnlineExamDB;
GO


IF OBJECT_ID('LoginAttempts', 'U') IS NOT NULL
    DROP TABLE LoginAttempts;
GO

CREATE TABLE LoginAttempts (
    AttemptID     INT IDENTITY(1,1) PRIMARY KEY,
    Email         VARCHAR(100) NOT NULL,
    StudentID     INT NULL,                          
    AttemptTime   DATETIME NOT NULL DEFAULT GETDATE(),
    IsSuccessful  BIT NOT NULL,
    CONSTRAINT FK_LoginAttempts_Students FOREIGN KEY (StudentID)
        REFERENCES Students(StudentID)
);
GO

IF OBJECT_ID('sp_StudentLogin', 'P') IS NOT NULL
    DROP PROCEDURE sp_StudentLogin;
GO

CREATE PROCEDURE sp_StudentLogin
    @Email    VARCHAR(100),
    @Password VARCHAR(100)
AS
BEGIN
    SET NOCOUNT ON;

    DECLARE @StudentID INT, @FullName VARCHAR(100);

    -- look up a matching student (case-sensitive password compare via collation)
    SELECT
        @StudentID = StudentID,
        @FullName  = FullName
    FROM Students
    WHERE Email = @Email
      AND Password = @Password COLLATE Latin1_General_CS_AS;

    BEGIN TRY
        BEGIN TRANSACTION;

        IF @StudentID IS NOT NULL
        BEGIN
            -- success: log it, then return the student's info
            INSERT INTO LoginAttempts (Email, StudentID, IsSuccessful)
            VALUES (@Email, @StudentID, 1);

            COMMIT TRANSACTION;

            SELECT
                @StudentID AS StudentID,
                @FullName  AS FullName,
                @Email     AS Email;
        END
        ELSE
        BEGIN
            -- failure: log it, return an empty result set
            INSERT INTO LoginAttempts (Email, StudentID, IsSuccessful)
            VALUES (@Email, NULL, 0);

            COMMIT TRANSACTION;

            SELECT
                CAST(NULL AS INT)         AS StudentID,
                CAST(NULL AS VARCHAR(100)) AS FullName,
                CAST(NULL AS VARCHAR(100)) AS Email;
        END
    END TRY
    BEGIN CATCH
        ROLLBACK TRANSACTION;
        THROW;
    END CATCH
END;
GO



EXEC sp_StudentLogin @Email = 'aarav.sharma@mail.com', @Password = 'pass123';

-- Wrong password
EXEC sp_StudentLogin @Email = 'aarav.sharma@mail.com', @Password = 'wrongpass';

-- See the audit trail
SELECT * FROM LoginAttempts ORDER BY AttemptTime DESC;

-- Bonus: count of failed attempts per email (useful for lockout logic later)
SELECT Email, COUNT(*) AS FailedAttempts
FROM LoginAttempts
WHERE IsSuccessful = 0
GROUP BY Email
HAVING COUNT(*) > 0;