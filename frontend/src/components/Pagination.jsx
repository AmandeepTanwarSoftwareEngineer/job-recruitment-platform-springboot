// Previous / Next buttons with "Page 2 of 4". page starts at 0. Hidden when there is only one page.
export default function Pagination({ page, totalPages, onPageChange, disabled }) {
  if (totalPages <= 1) {
    return null;
  }

  return (
    <div className="pagination">
      <button
        type="button"
        className="btn secondary small"
        disabled={disabled || page === 0}
        onClick={() => onPageChange(page - 1)}
      >
        Previous
      </button>
      <span className="muted">
        Page {page + 1} of {totalPages}
      </span>
      <button
        type="button"
        className="btn secondary small"
        disabled={disabled || page >= totalPages - 1}
        onClick={() => onPageChange(page + 1)}
      >
        Next
      </button>
    </div>
  );
}
