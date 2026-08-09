import { useEffect, useState, useCallback, useImperativeHandle, forwardRef } from "react";
import { api } from "../lib/api";
import MatchCard from "./MatchCard";

function SkeletonCard() {
  return (
    <div className="bg-white rounded-xl border border-gray-100 shadow-sm p-4 animate-pulse">
      <div className="h-4 bg-gray-200 rounded w-2/3 mb-2" />
      <div className="h-3 bg-gray-100 rounded w-1/3 mb-4" />
      <div className="h-3 bg-gray-100 rounded w-1/4" />
    </div>
  );
}

function EmptyState() {
  return (
    <div className="flex flex-col items-center justify-center text-center py-16 px-6">
      <div className="text-5xl mb-4" aria-hidden="true">
        🔍
      </div>
      <h3 className="text-gray-700 font-medium mb-1">No matches yet</h3>
      <p className="text-gray-400 text-sm max-w-sm">
        Set your preferences and check back after the next job ingestion
        cycle. We'll surface roles that fit as soon as they're available.
      </p>
    </div>
  );
}

const MatchesPanel = forwardRef(function MatchesPanel(_, ref) {
  const [matches, setMatches] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const fetchMatches = useCallback(async (targetPage = 0) => {
    setLoading(true);
    setError("");
    try {
      const result = await api.getMatches(targetPage, 20);
      setMatches(result.content || []);
      setPage(result.page ?? targetPage);
      setTotalPages(result.totalPages ?? 0);
    } catch (err) {
      // 404 means no preferences set yet / nothing to match against — treat as empty, not an error.
      if (err.status === 404) {
        setMatches([]);
        setTotalPages(0);
      } else {
        setError(err.message || "Failed to load matches.");
      }
    } finally {
      setLoading(false);
    }
  }, []);

  useImperativeHandle(ref, () => ({
    refresh: () => fetchMatches(0),
  }));

  async function handleStatusChange(jobId, status) {
    const previous = matches;
    // Optimistic update so the dropdown feels instant; rolled back if the request fails.
    setMatches((prev) => prev.map((m) => (m.jobId === jobId ? { ...m, status } : m)));
    try {
      await api.updateMatchStatus(jobId, status);
    } catch (err) {
      setMatches(previous);
      setError(err.message || "Failed to update status.");
    }
  }

  useEffect(() => {
    fetchMatches(0);
  }, [fetchMatches]);

  return (
    <div className="bg-white/60 rounded-2xl border border-gray-100 shadow-sm p-5 h-full">
      <div className="flex items-center justify-between mb-4">
        <h2 className="text-lg font-semibold text-gray-800">Matches</h2>
        {!loading && matches.length > 0 && (
          <span className="text-xs text-gray-400">
            Page {page + 1} of {totalPages}
          </span>
        )}
      </div>

      {error && (
        <div className="text-sm text-red-600 bg-red-50 border border-red-100 rounded-lg px-3 py-2 mb-4">
          {error}
        </div>
      )}

      {loading ? (
        <div className="space-y-3">
          {[...Array(4)].map((_, i) => (
            <SkeletonCard key={i} />
          ))}
        </div>
      ) : matches.length === 0 ? (
        <EmptyState />
      ) : (
        <>
          <div className="space-y-3">
            {matches.map((match) => (
              <MatchCard key={match.jobId} match={match} onStatusChange={handleStatusChange} />
            ))}
          </div>

          {totalPages > 1 && (
            <div className="flex items-center justify-center gap-3 mt-5">
              <button
                type="button"
                disabled={page <= 0}
                onClick={() => fetchMatches(page - 1)}
                className="px-3 py-1.5 text-sm rounded-lg border border-gray-200 text-gray-600 disabled:opacity-40 disabled:cursor-not-allowed hover:bg-gray-50 transition"
              >
                Prev
              </button>
              <span className="text-sm text-gray-500">
                {page + 1} / {totalPages}
              </span>
              <button
                type="button"
                disabled={page >= totalPages - 1}
                onClick={() => fetchMatches(page + 1)}
                className="px-3 py-1.5 text-sm rounded-lg border border-gray-200 text-gray-600 disabled:opacity-40 disabled:cursor-not-allowed hover:bg-gray-50 transition"
              >
                Next
              </button>
            </div>
          )}
        </>
      )}
    </div>
  );
});

export default MatchesPanel;
