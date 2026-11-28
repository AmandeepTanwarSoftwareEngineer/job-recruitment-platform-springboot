import { useState } from "react";
import { clearSession, loadSession, saveSession } from "./api";
import Home from "./components/Home";
import Landing from "./components/Landing";
import LoginForm from "./components/LoginForm";
import Navbar from "./components/Navbar";
import RegisterForm from "./components/RegisterForm";

export default function App() {
  // { token, user } of the signed-in user, or null. Read from localStorage once, when the page loads.
  const [session, setSession] = useState(() => loadSession());
  // Which public page is showing when signed out: "landing", "login" or "register".
  const [view, setView] = useState("landing");
  // Email of the account just created; the sign-in form shows a success note and fills it in.
  const [registeredEmail, setRegisteredEmail] = useState("");
  // True when the backend rejected the token (it lasts 1 hour), so we explain why they were signed out.
  const [sessionExpired, setSessionExpired] = useState(false);

  function navigate(name) {
    setView(name);
    setRegisteredEmail("");
    setSessionExpired(false);
  }

  function handleRegistered(email) {
    setView("login");
    setRegisteredEmail(email);
  }

  // data is the login response: { message, user, token }.
  function handleLogin(data) {
    saveSession(data.token, data.user);
    setSession({ token: data.token, user: data.user });
    setSessionExpired(false);
  }

  function handleLogout() {
    clearSession();
    setSession(null);
    navigate("landing");
  }

  function handleSessionExpired() {
    handleLogout();
    setSessionExpired(true);
    setView("login");
  }

  return (
    <>
      <Navbar view={view} signedIn={!!session} onNavigate={navigate} onLogout={handleLogout} />

      {session ? (
        <main className="page">
          <div className="card wide">
            <Home
              user={session.user}
              token={session.token}
              onSessionExpired={handleSessionExpired}
            />
          </div>
        </main>
      ) : view === "landing" ? (
        <Landing onNavigate={navigate} />
      ) : (
        <main className="page">
          <div className="card">
            <h1 className="brand">{view === "login" ? "Login" : "Create your account"}</h1>
            {sessionExpired && (
              <p className="message error notice">Your session expired. Please sign in again.</p>
            )}
            {view === "login" ? (
              <LoginForm registeredEmail={registeredEmail} onLogin={handleLogin} />
            ) : (
              <RegisterForm onRegistered={handleRegistered} />
            )}
          </div>
        </main>
      )}

      <footer className="footer">© Job Portal</footer>
    </>
  );
}
