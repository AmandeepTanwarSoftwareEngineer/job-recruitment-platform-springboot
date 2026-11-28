import { useEffect, useState } from "react";
import { getJson } from "../api";
import CandidateJobs from "./CandidateJobs";
import MyApplications from "./MyApplications";
import ProfileForm from "./ProfileForm";

// One section of the job seeker side panel at a time: profile, jobs (with Apply), or applications.
export default function CandidateDashboard({ token, section, onSessionExpired }) {
  const [status, setStatus] = useState("loading"); // "loading" | "ready" | "error"
  const [error, setError] = useState("");
  const [profile, setProfile] = useState(null); // CandidateResponse, or null if not created yet
  const [applications, setApplications] = useState([]); // ApplicationResponse list
  const [editingProfile, setEditingProfile] = useState(false);

  useEffect(() => {
    let ignore = false; // drop the answer if the dashboard was closed before it arrived

    async function load() {
      const [profileResult, applicationsResult] = await Promise.all([
        getJson("/api/candidates/me", token),
        getJson("/api/applications/mine", token),
      ]);
      if (ignore) return;

      const results = [profileResult, applicationsResult];
      if (results.some((result) => result.status === 401)) {
        onSessionExpired();
        return;
      }
      // A 404 from /candidates/me is not an error: it just means "no profile yet".
      const failed = results.find((result) => !result.ok && !(result === profileResult && result.status === 404));
      if (failed) {
        setError(failed.data.message);
        setStatus("error");
        return;
      }

      setProfile(profileResult.ok ? profileResult.data : null);
      setApplications(applicationsResult.data);
      setStatus("ready");
    }

    load();
    return () => {
      ignore = true;
    };
    // Only reload when the token changes; onSessionExpired is a new function on every App render.
  }, [token]);

  if (status === "loading") {
    return <p className="muted">Loading...</p>;
  }

  if (status === "error") {
    return <p className="message error notice">{error}</p>;
  }

  function handleProfileSaved(saved) {
    setProfile(saved);
    setEditingProfile(false);
  }

  const statusByJobId = new Map(applications.map((application) => [application.jobId, application.status]));

  if (section === "jobs") {
    return (
      <CandidateJobs
        token={token}
        statusByJobId={statusByJobId}
        hasProfile={profile !== null}
        onApplied={(application) => setApplications((current) => [application, ...current])}
        onSessionExpired={onSessionExpired}
      />
    );
  }

  if (section === "applications") {
    return (
      <>
        <h2 className="panel-title">My applications ({applications.length})</h2>
        <MyApplications applications={applications} />
      </>
    );
  }

  return (
    <>
      <div className="panel-header">
        <h2 className="panel-title">My profile</h2>
        {profile && !editingProfile && (
          <button type="button" className="btn secondary small" onClick={() => setEditingProfile(true)}>
            Edit
          </button>
        )}
      </div>

      {!profile ? (
        <>
          <p className="muted notice">Create your profile before applying. Recruiters see it with your application.</p>
          <ProfileForm token={token} profile={null} onSaved={handleProfileSaved} onSessionExpired={onSessionExpired} />
        </>
      ) : editingProfile ? (
        <ProfileForm
          token={token}
          profile={profile}
          onSaved={handleProfileSaved}
          onCancel={() => setEditingProfile(false)}
          onSessionExpired={onSessionExpired}
        />
      ) : (
        <dl className="details">
          <dt>Skills</dt>
          <dd>{profile.skills}</dd>
          <dt>Experience</dt>
          <dd>{profile.experienceYears != null ? `${profile.experienceYears} years` : "-"}</dd>
          <dt>Phone</dt>
          <dd>{profile.phone || "-"}</dd>
          <dt>Location</dt>
          <dd>{profile.currentLocation || "-"}</dd>
          <dt>Resume</dt>
          <dd>
            {profile.resumeUrl ? (
              <a href={profile.resumeUrl} target="_blank" rel="noreferrer">
                Open resume
              </a>
            ) : (
              "-"
            )}
          </dd>
        </dl>
      )}
    </>
  );
}
