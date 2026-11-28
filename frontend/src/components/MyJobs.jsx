import usePagedJobs from "../usePagedJobs";
import JobList from "./JobList";
import Pagination from "./Pagination";

// The recruiter's own jobs (GET /api/jobs/mine), 5 per page. Loads each time the section opens,
// so a job just posted shows up here.
export default function MyJobs({ token, onSessionExpired }) {
  const { jobs, page, setPage, totalPages, totalElements, loading, error } = usePagedJobs(
    "/api/jobs/mine",
    token,
    onSessionExpired
  );

  return (
    <>
      <h2 className="panel-title">My jobs{error ? "" : ` (${totalElements})`}</h2>

      {error && <p className="message error">{error}</p>}
      {loading && <p className="muted">Loading...</p>}
      {!loading && !error && <JobList jobs={jobs} />}
      <Pagination page={page} totalPages={totalPages} onPageChange={setPage} disabled={loading} />
    </>
  );
}
