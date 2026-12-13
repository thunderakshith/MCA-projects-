USE OnlineExamDB;
GO
CREATE OR ALTER PROCEDURE sp_desc
    @TableName SYSNAME
AS
BEGIN
    SET NOCOUNT ON;
    SELECT c.COLUMN_NAME AS Name,
           CASE WHEN c.IS_NULLABLE = 'NO' THEN 'NOT NULL' ELSE '' END AS [Null?],
           UPPER(c.DATA_TYPE)
             + CASE
                 WHEN c.CHARACTER_MAXIMUM_LENGTH IS NOT NULL
                   THEN '(' + CASE WHEN c.CHARACTER_MAXIMUM_LENGTH = -1 THEN 'MAX'
                                   ELSE CAST(c.CHARACTER_MAXIMUM_LENGTH AS VARCHAR(10)) END + ')'
                 WHEN c.DATA_TYPE IN ('decimal','numeric')
                   THEN '(' + CAST(c.NUMERIC_PRECISION AS VARCHAR(10)) + ','
                            + CAST(c.NUMERIC_SCALE AS VARCHAR(10)) + ')'
                 ELSE '' END AS Type
    FROM INFORMATION_SCHEMA.COLUMNS c
    WHERE c.TABLE_NAME = @TableName
    ORDER BY c.ORDINAL_POSITION;
END;
GO