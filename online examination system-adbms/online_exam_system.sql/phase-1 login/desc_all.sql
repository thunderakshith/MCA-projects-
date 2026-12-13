USE OnlineExamDB;
GO
CREATE OR ALTER PROCEDURE sp_desc
    @TableName SYSNAME
AS
BEGIN
    SET NOCOUNT ON;
    DECLARE @t TABLE (Pos INT, Nm VARCHAR(128), Nl VARCHAR(8), Ty VARCHAR(40));

    INSERT INTO @t
    SELECT c.ORDINAL_POSITION,
           UPPER(c.COLUMN_NAME),
           CASE WHEN c.IS_NULLABLE = 'NO' THEN 'NOT NULL' ELSE '' END,
           UPPER(c.DATA_TYPE)
             + CASE
                 WHEN c.CHARACTER_MAXIMUM_LENGTH IS NOT NULL
                   THEN '(' + CASE WHEN c.CHARACTER_MAXIMUM_LENGTH = -1 THEN 'MAX'
                                   ELSE CAST(c.CHARACTER_MAXIMUM_LENGTH AS VARCHAR(10)) END + ')'
                 WHEN c.DATA_TYPE IN ('decimal','numeric')
                   THEN '(' + CAST(c.NUMERIC_PRECISION AS VARCHAR(10)) + ','
                            + CAST(c.NUMERIC_SCALE AS VARCHAR(10)) + ')'
                 ELSE '' END
    FROM INFORMATION_SCHEMA.COLUMNS c
    WHERE c.TABLE_NAME = @TableName;

    IF NOT EXISTS (SELECT 1 FROM @t)
    BEGIN
        PRINT 'ERROR: object ' + @TableName + ' does not exist';
        RETURN;
    END;

    DECLARE @w1 INT = (SELECT MAX(LEN(Nm)) FROM @t);
    DECLARE @w3 INT = (SELECT MAX(LEN(Ty)) FROM @t);
    IF @w1 < 4 SET @w1 = 4;
    IF @w3 < 4 SET @w3 = 4;

    PRINT ' ' + LEFT('Name' + SPACE(@w1), @w1) + ' ' + 'Null?   ' + ' ' + 'Type';
    PRINT ' ' + REPLICATE('-', @w1) + ' ' + REPLICATE('-', 8) + ' ' + REPLICATE('-', @w3);

    DECLARE @nm VARCHAR(128), @nl VARCHAR(8), @ty VARCHAR(40);
    DECLARE cur CURSOR LOCAL FAST_FORWARD FOR SELECT Nm, Nl, Ty FROM @t ORDER BY Pos;
    OPEN cur;
    FETCH NEXT FROM cur INTO @nm, @nl, @ty;
    WHILE @@FETCH_STATUS = 0
    BEGIN
        PRINT ' ' + LEFT(@nm + SPACE(@w1), @w1) + ' ' + LEFT(@nl + SPACE(8), 8) + ' ' + @ty;
        FETCH NEXT FROM cur INTO @nm, @nl, @ty;
    END;
    CLOSE cur;
    DEALLOCATE cur;
END;
GO

SET NOCOUNT ON;
PRINT 'SQL> DESC STUDENTS;';
EXEC sp_desc 'Students';
PRINT '';
PRINT 'SQL> DESC EXAMS;';
EXEC sp_desc 'Exams';
PRINT '';
PRINT 'SQL> DESC QUESTIONS;';
EXEC sp_desc 'Questions';
PRINT '';
PRINT 'SQL> DESC STUDENT_EXAMS;';
EXEC sp_desc 'Student_Exams';
PRINT '';
PRINT 'SQL> DESC RESULTS;';
EXEC sp_desc 'Results';
PRINT '';
PRINT 'SQL> DESC LOGINATTEMPTS;';
EXEC sp_desc 'LoginAttempts';
PRINT '';
PRINT 'SQL> DESC STUDENTANSWERS;';
EXEC sp_desc 'StudentAnswers';
GO