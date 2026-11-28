import usePagedJobs from "../usePagedJobs";
import JobList from "./JobList";
import Pagination from "./Pagination";

// "All jobs" for a recruiter: every job (GET /api/jobs) from all companies, 5 per page.
export default function AllJobs({ token, onSessionExpired }) {
  const { jobs, page, setPage, totalPages, totalElements, loading, error, reload } = usePagedJobs(
    "/api/jobs",
    token,
    onSessionExpired
  );

  return (
    <>
      <div className="panel-header">
        <h2 className="panel-title">All jobs{error ? "" : ` (${totalElements})`}</h2>
        <button type="button" className="btn secondary small" onClick={reload}>
          Refresh
        </button>
      </div>

      {error && <p className="message error">{error}</p>}
      {loading && <p className="muted">Loading...</p>}
      {!loading && !error && <JobList jobs={jobs} showCompany />}
      <Pagination page={page} totalPages={totalPages} onPageChange={setPage} disabled={loading} />
    </>
  );
}
