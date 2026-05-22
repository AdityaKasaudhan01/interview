const BASE_URL = "http://localhost:8080/api/auth";

// LOGIN
async function login() {
    const username = document.getElementById("loginUsername").value;
    const password = document.getElementById("loginPassword").value;

    try {
        const res = await fetch(`${BASE_URL}/login`, {
            method: "POST",
            headers: {"Content-Type": "application/json"},
            body: JSON.stringify({ username, password })
        });

        const data = await res.text();

        if (res.ok) {
            localStorage.setItem("token", data);
            alert("Login successful 🚀");
            window.location.href = "index.html";
        } else {
            alert("Invalid credentials ❌");
        }

    } catch (err) {
        console.error(err);
        alert("Server error");
    }
}

// REGISTER
async function register() {
    const username = document.getElementById("regUsername").value;
    const password = document.getElementById("regPassword").value;

    try {
        const res = await fetch(`${BASE_URL}/register`, {
            method: "POST",
            headers: {"Content-Type": "application/json"},
            body: JSON.stringify({ username, password })
        });

        if (res.ok) {
            alert("Registered successfully ✅");
            window.location.href = "login.html";
        } else {
            alert("Registration failed ❌");
        }

    } catch (err) {
        console.error(err);
        alert("Server error");
    }
}

// LOGOUT
function logout() {
    localStorage.removeItem("token");
    window.location.href = "login.html";
}