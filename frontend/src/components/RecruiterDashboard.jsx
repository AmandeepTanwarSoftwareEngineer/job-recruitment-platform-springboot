import { useEffect, useState } from "react";
import { getJson } from "../api";
import AllJobs from "./AllJobs";
import CompanyForm from "./CompanyForm";
import JobForm from "./JobForm";
import MyJobs from "./MyJobs";
import ReceivedApplications from "./ReceivedApplications";

// One section of the recruiter side panel at a time (company, post a job, my jobs, all jobs, applications).
// Without a company, every section except "All jobs" shows the create-company form.
export default function RecruiterDashboard({ token, section, onSessionExpired }) {
  const [status, setStatus] = useState("loading"); // "loading" | "ready" | "error"
  const [error, setError] = useState("");
  const [company, setCompany] = useState(null); // CompanyResponse, or null if not created yet

  // Load the company once, when the dashboard opens. Job lists load (paged) in their own sections.
  useEffect(() => {
    let ignore = false; // drop the answer if the dashboard was closed before it arrived

    async function load() {
      const companyResult = await getJson("/api/companies/me", token);
      if (ignore) return;

      if (companyResult.status === 401) {
        onSessionExpired();
        return;
      }
      // A 404 from /companies/me is not an error: it just means "no company yet".
      if (!companyResult.ok && companyResult.status !== 404) {
        setError(companyResult.data.message);
        setStatus("error");
        return;
      }

      setCompany(companyResult.ok ? companyResult.data : null);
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

  // All jobs does not need a company.
  if (section === "alljobs") {
    return <AllJobs token={token} onSessionExpired={onSessionExpired} />;
  }

  if (!company) {
    return (
      <>
        <h2 className="panel-title">Create your company</h2>
        <p className="muted notice">You need a company before you can post jobs.</p>
        <CompanyForm token={token} onCreated={setCompany} onSessionExpired={onSessionExpired} />
      </>
    );
  }

  if (section === "company") {
    return (
      <>
        <h2 className="panel-title">My company</h2>
        <dl className="details">
          <dt>Name</dt>
          <dd>{company.name}</dd>
          <dt>Location</dt>
          <dd>{company.location || "-"}</dd>
          <dt>About</dt>
          <dd>{company.description || "-"}</dd>
        </dl>
      </>
    );
  }

  if (section === "post") {
    return (
      <>
        <h2 className="panel-title">Post a job</h2>
        <JobForm token={token} onCreated={() => {}} onSessionExpired={onSessionExpired} />
      </>
    );
  }

  if (section === "myjobs") {
    return <MyJobs token={token} onSessionExpired={onSessionExpired} />;
  }

  return <ReceivedApplications token={token} onSessionExpired={onSessionExpired} />;
}
