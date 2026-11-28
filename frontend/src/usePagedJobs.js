import { useEffect, useState } from "react";
import { getJson } from "./api";

// Loads one page (5 jobs) of a jobs endpoint such as "/api/jobs" or "/api/jobs/mine".
// The backend answers { content, page, totalPages, totalElements }; page starts at 0.
export default function usePagedJobs(url, token, onSessionExpired) {
  const [page, setPage] = useState(0);
  const [reloadKey, setReloadKey] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [result, setResult] = useState({ content: [], totalPages: 0, totalElements: 0 });

  useEffect(() => {
    let ignore = false; // drop the answer if another page was asked for before it arrived

    async function load() {
      setLoading(true);
      setError("");
      const { ok, status, data } = await getJson(`${url}?page=${page}`, token);
      if (ignore) return;
      setLoading(false);

      if (status === 401) {
        onSessionExpired();
        return;
      }
      if (!ok) {
        setError(data.message);
        return;
      }
      // The last page can disappear (e.g. jobs were removed): step back to the new last page.
      if (data.content.length === 0 && page > 0) {
        setPage(Math.max(data.totalPages - 1, 0));
        return;
      }
      setResult(data);
    }

    load();
    return () => {
      ignore = true;
    };
    // onSessionExpired is a new function on every App render, so it is left out on purpose.
  }, [url, token, page, reloadKey]);

  return {
    jobs: result.content,
    totalPages: result.totalPages,
    totalElements: result.totalElements,
    page,
    setPage,
    loading,
    error,
    reload: () => setReloadKey((key) => key + 1),
  };
}
