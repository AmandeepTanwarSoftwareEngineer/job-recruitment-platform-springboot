import usePagedJobs from "../usePagedJobs";
import JobBoard from "./JobBoard";
import Pagination from "./Pagination";

// The job seeker's "Jobs" section: every job (GET /api/jobs) with Apply, 5 per page.
export default function CandidateJobs({ token, statusByJobId, hasProfile, onApplied, onSessionExpired }) {
  const { jobs, page, setPage, totalPages, totalElements, loading, error, reload } = usePagedJobs(
    "/api/jobs",
    token,
    onSessionExpired
  );

  return (
    <>
      <div className="panel-header">
        <h2 className="panel-title">Jobs{error ? "" : ` (${totalElements})`}</h2>
        <button type="button" className="btn secondary small" onClick={reload}>
          Refresh
        </button>
      </div>

      {error && <p className="message error">{error}</p>}
      {loading && <p className="muted">Loading...</p>}
      {!loading && !error && (
        <JobBoard
          token={token}
          jobs={jobs}
          statusByJobId={statusByJobId}
          hasProfile={hasProfile}
          onApplied={onApplied}
          onSessionExpired={onSessionExpired}
        />
      )}
      <Pagination page={page} totalPages={totalPages} onPageChange={setPage} disabled={loading} />
    </>
  );
}
