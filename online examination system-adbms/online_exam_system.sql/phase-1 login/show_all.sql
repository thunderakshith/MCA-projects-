USE OnlineExamDB;
GO
PRINT '===== STUDENTS =====';
SELECT StudentID, FullName, Email, Phone, DOB, RegisteredOn FROM Students;
GO
PRINT '===== EXAMS =====';
SELECT * FROM Exams;
GO
PRINT '===== QUESTIONS =====';
SELECT QuestionID, ExamID, QuestionText, CorrectOption, Marks FROM Questions;
GO
PRINT '===== STUDENT_EXAMS (registrations) =====';
SELECT * FROM Student_Exams;
GO
PRINT '===== RESULTS (latest) =====';
SELECT * FROM Results;
GO
PRINT '===== EXAM ATTEMPTS (history) =====';
SELECT * FROM ExamAttempts;
GO
PRINT '===== LOGIN ATTEMPTS =====';
SELECT * FROM LoginAttempts;
GO
PRINT '===== STUDENT ANSWERS =====';
SELECT * FROM StudentAnswers;
GO