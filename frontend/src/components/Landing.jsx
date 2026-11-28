// Public landing page shown before sign-in.
export default function Landing({ onNavigate }) {
  return (
    <div className="landing">
      <section className="hero">
        <h1>
          Find your next role on <span>Job Portal</span>
        </h1>
        <p>
          Job seekers browse openings and apply in a few clicks. Recruiters post jobs and manage
          applications in one place.
        </p>
        <div className="hero-actions">
          <button type="button" className="nav-link primary" onClick={() => onNavigate("register")}>
            Get started
          </button>
          <button type="button" className="nav-link" onClick={() => onNavigate("login")}>
            Login
          </button>
        </div>
      </section>

      <section className="features">
        <div className="feature">
          <h3>Browse jobs</h3>
          <p>See the latest openings from companies, newest first.</p>
        </div>
        <div className="feature">
          <h3>Apply easily</h3>
          <p>Build your profile once and apply to any job with a short note.</p>
        </div>
        <div className="feature">
          <h3>Hire faster</h3>
          <p>Recruiters post jobs and move applicants from applied to hired.</p>
        </div>
      </section>
    </div>
  );
}
