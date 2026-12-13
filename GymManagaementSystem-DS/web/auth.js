// Session handling for the main app page (the login page has its own script).
// This file must be loaded BEFORE app.js.
(function () {
  const realFetch = window.fetch.bind(window);

  // If the server ever answers "401 Unauthorized" (session expired, or you signed
  // out in another tab), send the user back to the login page.
  window.fetch = async function (...args) {
    const response = await realFetch(...args);
    if (response.status === 401) {
      window.location.replace("/login.html");
      // The browser is leaving this page, so never hand the error message back to the
      // rest of the page's code (it would try to read it as normal data).
      return new Promise(() => {});
    }
    return response;
  };

  // Show who is signed in.
  async function showUser() {
    try {
      const response = await realFetch("/api/auth/status");
      const status = await response.json();
      if (!status.loggedIn) {
        window.location.replace("/login.html");
        return;
      }
      document.getElementById("userName").textContent = "Signed in as " + status.displayName;
    } catch (err) {
      // Server unreachable: leave the page as it is.
    }
  }

  // Log out: end the session on the server, then go to the login page.
  document.getElementById("logoutBtn").addEventListener("click", async () => {
    try {
      await realFetch("/api/auth/logout", { method: "POST" });
    } finally {
      window.location.replace("/login.html");
    }
  });

  showUser();
})();