// ==========================================
// AI INTERVIEW COACH - SCRIPT.JS
// ==========================================

/**
 * Generate a sharp, tailored technical question using the Gemini API via our backend.
 */
async function generateQuestion() {
    const role = document.getElementById("role").value;
    const track = document.getElementById("track").value;
    const difficulty = document.getElementById("difficulty").value;
    const techStack = document.getElementById("techStack").value;
    const generateBtn = document.getElementById("generateBtn");
    const questionTextarea = document.getElementById("question");

    // Loading State
    const originalBtnHTML = generateBtn.innerHTML;
    generateBtn.disabled = true;
    generateBtn.innerHTML = `<span>⏳ Crafting Question...</span>`;
    questionTextarea.value = "🤖 Designing your customized interview challenge using AI... Please wait.";

    try {
        const response = await fetch("http://localhost:8080/api/interview/generate", {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "Authorization": "Bearer " + localStorage.getItem("token")
            },
            body: JSON.stringify({ role, track, difficulty, techStack })
        });

        if (!response.ok) {
            let errMsg = `Error ${response.status}`;
            try {
                const errData = await response.json();
                if (errData && errData.error) {
                    errMsg = errData.error;
                }
            } catch (e) {
                const errText = await response.text();
                if (errText) errMsg += `: ${errText}`;
            }
            throw new Error(errMsg);
        }

        const data = await response.json();
        
        // Populate the active question text box
        questionTextarea.value = data.question || "";
        
        // Dynamic Focus on Answer for instant seamless workflow
        document.getElementById("answer").focus();

    } catch (error) {
        console.error(error);
        alert(`Failed to generate AI question:\n${error.message}`);
        questionTextarea.value = "";
    } finally {
        generateBtn.disabled = false;
        generateBtn.innerHTML = originalBtnHTML;
    }
}

/**
 * Submit the active question and candidate answer for structured evaluation by Gemini.
 */
async function evaluateAnswer() {
    const question = document.getElementById("question").value;
    const answer = document.getElementById("answer").value;
    const resultDiv = document.getElementById("result");
    const evaluateBtn = document.getElementById("evaluateBtn");
    const downloadBtn = document.getElementById("downloadBtn");

    if (!question || !question.trim()) {
        alert("Please provide or generate a question first!");
        return;
    }
    if (!answer || !answer.trim()) {
        alert("Please write your answer before evaluating!");
        return;
    }

    // Dynamic Loading Animation
    evaluateBtn.disabled = true;
    const originalBtnText = evaluateBtn.innerHTML;
    evaluateBtn.innerHTML = `<span>⏳ Evaluating Answer...</span>`;
    downloadBtn.classList.add("download-hidden");

    resultDiv.innerHTML = `
        <div class="loader-container">
            <div class="loader-spinner"></div>
            <p class="loader-text">AI is analyzing technical accuracy and communication...</p>
        </div>
    `;

    try {
        const response = await fetch("http://localhost:8080/api/interview/evaluate", {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "Authorization": "Bearer " + localStorage.getItem("token")
            },
            body: JSON.stringify({ question, answer })
        });

        if (!response.ok) {
            let errMsg = `Error ${response.status}`;
            try {
                const errData = await response.json();
                if (errData && errData.error) {
                    errMsg = errData.error;
                }
            } catch (e) {
                const errText = await response.text();
                if (errText) errMsg += `: ${errText}`;
            }
            resultDiv.innerHTML = `
                <div class="empty-state">
                    <span class="empty-icon">❌</span>
                    <p style="color: #fca5a5;">Evaluation Error: ${errMsg}</p>
                </div>
            `;
            return;
        }

        const data = await response.json();

        // Map score to custom badge classes & labels
        let scoreClass = 'score-poor';
        let scoreLabel = 'Fundamental Knowledge Issues';
        
        if (data.score >= 9) {
            scoreClass = 'score-excellent';
            scoreLabel = 'Production-Grade Excellence!';
        } else if (data.score >= 7) {
            scoreClass = 'score-good';
            scoreLabel = 'Conceptually Solid Response';
        } else if (data.score >= 4) {
            scoreClass = 'score-needs-improvement';
            scoreLabel = 'Partial Understanding / Needs Depth';
        }

        // Render premium results layout
        resultDiv.innerHTML = `
            <div class="result-card" id="result-card" data-result-id="${data.id}">
                
                <div class="score-badge-container">
                    <div class="score-badge ${scoreClass}">${data.score}</div>
                    <div class="score-meta">
                        <h4>Score: ${data.score}/10</h4>
                        <p>${scoreLabel}</p>
                    </div>
                </div>

                <div class="feedback-box">
                    <p>${data.feedback}</p>
                </div>

                <div class="grid-eval">
                    <div class="eval-block eval-strengths">
                        <h5>⚡ Key Strengths</h5>
                        <ul class="eval-list">
                            ${formatBullets(data.strengths)}
                        </ul>
                    </div>

                    <div class="eval-block eval-weaknesses">
                        <h5>⚠️ Areas for Improvement</h5>
                        <ul class="eval-list">
                            ${formatBullets(data.weaknesses)}
                        </ul>
                    </div>
                </div>

                <div class="model-answer-block">
                    <h5>💡 Suggested Expert Model Answer</h5>
                    <div class="model-answer-content">${escapeHTML(data.suggestedAnswer || "No suggested answer provided.")}</div>
                </div>

            </div>
        `;

        // Unhide Download Button
        downloadBtn.classList.remove("download-hidden");
        downloadBtn.scrollIntoView({ behavior: 'smooth' });

    } catch (error) {
        console.error(error);
        resultDiv.innerHTML = `
            <div class="empty-state">
                <span class="empty-icon">❌</span>
                <p style="color: #fca5a5;">Network error: ${error.message}</p>
            </div>
        `;
    } finally {
        evaluateBtn.disabled = false;
        evaluateBtn.innerHTML = originalBtnText;
    }
}

/**
 * Download generated PDF report for the active evaluation from the visible card ID.
 */
async function downloadReport() {
    const resultCard = document.querySelector("#result-card");
    const resultId   = resultCard ? resultCard.dataset.resultId : null;

    if (!resultCard || !resultId) {
        alert("No evaluation report found. Please evaluate an answer first.");
        return;
    }

    try {
        const response = await fetch(`http://localhost:8080/api/interview/report/${resultId}`, {
            headers: {
                "Authorization": "Bearer " + localStorage.getItem("token")
            }
        });

        if (!response.ok) {
            alert("Failed to download PDF report: HTTP " + response.status);
            return;
        }

        const blob = await response.blob();
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement("a");
        a.href = url;
        a.download = `interview_report_${resultId}.pdf`;
        a.click();
        window.URL.revokeObjectURL(url);

    } catch (error) {
        alert("Download error: " + error.message);
    }
}

// ── Helpers ────────────────────────────────=================================

/**
 * Format bulleted text blocks returned by Gemini
 */
function formatBullets(text) {
    if (!text || text.trim() === "") {
        return "<li>No detailed points generated.</li>";
    }
    return text.split('\n')
        .map(line => line.trim())
        .filter(line => line.length > 0)
        .map(line => {
            // Remove leading markdown list tokens like *, -, +, or bullet characters
            let clean = line.replace(/^[\*\-\+\•\d\.\)]\s*/, '');
            return `<li>${clean}</li>`;
        })
        .join('');
}

/**
 * Helper to escape HTML tags to prevent XSS in monospace content block
 */
function escapeHTML(str) {
    return str
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#039;");
}
