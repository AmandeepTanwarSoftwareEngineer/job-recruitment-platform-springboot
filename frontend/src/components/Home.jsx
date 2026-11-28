import { useState } from "react";
import CandidateDashboard from "./CandidateDashboard";
import RecruiterDashboard from "./RecruiterDashboard";

// Side-panel buttons for each role. Each button opens one section on its own.
const RECRUITER_SECTIONS = [
  { id: "company", label: "My company" },
  { id: "post", label: "Post a job" },
  { id: "myjobs", label: "My jobs" },
  { id: "alljobs", label: "All jobs" },
  { id: "received", label: "Applications received" },
];

const CANDIDATE_SECTIONS = [
  { id: "profile", label: "My profile" },
  { id: "jobs", label: "Jobs" },
  { id: "applications", label: "My applications" },
];

// Shown after signing in: a left side panel with buttons, and the chosen section on the right.
export default function Home({ user, token, onSessionExpired }) {
  const isRecruiter = user.role === "RECRUITER";
  const sections = isRecruiter ? RECRUITER_SECTIONS : CANDIDATE_SECTIONS;
  const [section, setSection] = useState(sections[0].id);

  return (
    <div className="dashboard">
      <aside className="sidebar">
        <div className="sidebar-user">
          <strong>{user.name}</strong>
          <span className="muted block">{isRecruiter ? "Recruiter" : "Job seeker"}</span>
          <span className="muted block email">{user.email}</span>
        </div>

        <nav className="sidebar-nav">
          {sections.map((item) => (
            <button
              key={item.id}
              type="button"
              className={section === item.id ? "side-btn active" : "side-btn"}
              onClick={() => setSection(item.id)}
            >
              {item.label}
            </button>
          ))}
        </nav>
      </aside>

      <section className="content">
        {isRecruiter ? (
          <RecruiterDashboard token={token} section={section} onSessionExpired={onSessionExpired} />
        ) : (
          <CandidateDashboard token={token} section={section} onSessionExpired={onSessionExpired} />
        )}
      </section>
    </div>
  );
}
