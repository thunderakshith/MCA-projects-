/* ============================================================
   PHASE 1 + PHASE 2 - API
   Thin Express layer over SQL Server stored procedures.
   All real logic (validation, grading, transactions) lives in SQL.
   ============================================================ */

require('dotenv').config();
const express = require('express');
const cors = require('cors');
const sql = require('mssql');
const path = require('path');

const app = express();
app.use(cors());
app.use(express.json());
app.use(express.static(path.join(__dirname, 'public')));

const dbConfig = {
    user: process.env.DB_USER,
    password: process.env.DB_PASSWORD,
    server: process.env.DB_SERVER || 'localhost',
    database: process.env.DB_DATABASE || 'OnlineExamDB',
    port: parseInt(process.env.DB_PORT, 10) || 1433,
    options: {
        encrypt: false,
        trustServerCertificate: true,
    },
};

let pool;
async function getPool() {
    if (pool) return pool;
    pool = await sql.connect(dbConfig);
    return pool;
}

// ---- PHASE 1: Login ----
app.post('/api/login', async (req, res) => {
    const { email, password } = req.body;
    if (!email || !password) {
        return res.status(400).json({ success: false, message: 'Email and password are required.' });
    }
    try {
        const conn = await getPool();
        const result = await conn.request()
            .input('Email', sql.VarChar(100), email)
            .input('Password', sql.VarChar(100), password)
            .execute('sp_StudentLogin');

        const row = result.recordset[0];
        if (row && row.StudentID) {
            return res.json({
                success: true,
                student: { studentId: row.StudentID, fullName: row.FullName, email: row.Email },
            });
        }
        return res.status(401).json({ success: false, message: 'Invalid email or password.' });
    } catch (err) {
        console.error('Login error:', err);
        return res.status(500).json({ success: false, message: 'Server error. Please try again.' });
    }
});

// ---- PHASE 2: Exams ----

app.get('/api/exams', async (req, res) => {
    const studentId = parseInt(req.query.studentId, 10);
    if (!studentId) {
        return res.status(400).json({ success: false, message: 'studentId is required.' });
    }
    try {
        const conn = await getPool();
        const result = await conn.request()
            .input('StudentID', sql.Int, studentId)
            .execute('sp_GetAvailableExams');
        return res.json({ success: true, exams: result.recordset });
    } catch (err) {
        console.error('Get exams error:', err);
        return res.status(500).json({ success: false, message: 'Server error. Please try again.' });
    }
});

app.post('/api/exams/register', async (req, res) => {
    const { studentId, examId } = req.body;
    if (!studentId || !examId) {
        return res.status(400).json({ success: false, message: 'studentId and examId are required.' });
    }
    try {
        const conn = await getPool();
        await conn.request()
            .input('StudentID', sql.Int, studentId)
            .input('ExamID', sql.Int, examId)
            .execute('sp_RegisterStudentForExam');
        return res.json({ success: true, message: 'Registered successfully.' });
    } catch (err) {
        console.error('Register error:', err);
        return res.status(500).json({ success: false, message: err.message || 'Could not register for this exam.' });
    }
});

app.get('/api/exams/:examId/questions', async (req, res) => {
    const examId = parseInt(req.params.examId, 10);
    try {
        const conn = await getPool();
        const result = await conn.request()
            .input('ExamID', sql.Int, examId)
            .execute('sp_GetExamQuestions');
        return res.json({ success: true, questions: result.recordset });
    } catch (err) {
        console.error('Get questions error:', err);
        return res.status(500).json({ success: false, message: 'Server error. Please try again.' });
    }
});

app.post('/api/exams/:examId/submit', async (req, res) => {
    const examId = parseInt(req.params.examId, 10);
    const { studentId, answers } = req.body;

    if (!studentId || !Array.isArray(answers) || answers.length === 0) {
        return res.status(400).json({ success: false, message: 'studentId and answers[] are required.' });
    }

    try {
        const conn = await getPool();

        const table = new sql.Table('AnswerTableType');
        table.columns.add('QuestionID', sql.Int);
        table.columns.add('SelectedOption', sql.Char(1));
        answers.forEach(a => table.rows.add(a.questionId, a.selectedOption));

        const result = await conn.request()
            .input('StudentID', sql.Int, studentId)
            .input('ExamID', sql.Int, examId)
            .input('Answers', table)
            .execute('sp_SubmitExamAttemptV2');

        const row = result.recordset[0];
        return res.json({ success: true, result: row });
    } catch (err) {
        console.error('Submit exam error:', err);
        return res.status(500).json({ success: false, message: err.message || 'Could not submit exam.' });
    }
});

app.get('/api/students/:studentId/dashboard', async (req, res) => {
    const studentId = parseInt(req.params.studentId, 10);
    try {
        const conn = await getPool();
        const result = await conn.request()
            .input('StudentID', sql.Int, studentId)
            .execute('sp_GetStudentDashboard');
        return res.json({ success: true, results: result.recordset });
    } catch (err) {
        console.error('Dashboard error:', err);
        return res.status(500).json({ success: false, message: 'Server error. Please try again.' });
    }
});

app.get('/api/students/:studentId/attempts', async (req, res) => {
    const studentId = parseInt(req.params.studentId, 10);
    try {
        const conn = await getPool();
        const result = await conn.request()
            .input('StudentID', sql.Int, studentId)
            .execute('sp_GetAttemptHistory');
        return res.json({ success: true, attempts: result.recordset });
    } catch (err) {
        console.error('Attempts error:', err);
        return res.status(500).json({ success: false, message: 'Server error. Please try again.' });
    }
});

app.get('/api/health', (_req, res) => res.json({ status: 'ok' }));

const PORT = process.env.PORT || 3000;
app.listen(PORT, () => console.log(`Server running at http://localhost:${PORT}`));