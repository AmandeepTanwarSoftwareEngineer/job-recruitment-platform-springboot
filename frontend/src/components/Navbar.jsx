// Top bar. Logged out: brand, then Login and Register on the left. Logged in: brand and Sign out.
export default function Navbar({ view, signedIn, onNavigate, onLogout }) {
  return (
    <header className="navbar">
      <button type="button" className="navbar-brand" onClick={() => onNavigate("landing")}>
        Job<span>Portal</span>
      </button>

      <div className="navbar-actions">
        {signedIn ? (
          <button type="button" className="nav-link" onClick={onLogout}>
            Sign out
          </button>
        ) : (
          <>
            <button
              type="button"
              className={view === "login" ? "nav-link active" : "nav-link"}
              onClick={() => onNavigate("login")}
            >
              Login
            </button>
            <button
              type="button"
              className="nav-link primary"
              onClick={() => onNavigate("register")}
            >
              Register
            </button>
          </>
        )}
      </div>
    </header>
  );
}
