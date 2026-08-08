const STATUS_STYLES = {
  PENDING: "bg-amber-50 text-amber-700 border-amber-200",
  VIEWED: "bg-blue-50 text-blue-700 border-blue-200",
  APPLIED: "bg-green-50 text-green-700 border-green-200",
  DISMISSED: "bg-gray-100 text-gray-500 border-gray-200",
};

function scoreColor(score) {
  if (score >= 80) return "bg-green-100 text-green-700";
  if (score >= 50) return "bg-amber-100 text-amber-700";
  return "bg-gray-100 text-gray-600";
}

export default function MatchCard({ match }) {
  const statusStyle = STATUS_STYLES[match.status] || STATUS_STYLES.PENDING;

  return (
    <div className="bg-white rounded-xl border border-gray-100 shadow-sm p-4 flex flex-col gap-2 hover:shadow-md transition">
      <div className="flex items-start justify-between gap-3">
        <div>
          <h3 className="font-semibold text-gray-900">{match.title}</h3>
          <p className="text-sm text-gray-500">{match.companyName}</p>
        </div>
        <span
          className={`shrink-0 text-xs font-semibold px-2.5 py-1 rounded-full ${scoreColor(
            match.score,
          )}`}
        >
          {match.score}
        </span>
      </div>

      <div className="flex items-center justify-between mt-1">
        <div className="flex items-center gap-2">
          {match.location && (
            <span className="text-xs text-gray-400">{match.location}</span>
          )}
          <span
            className={`text-xs font-medium px-2 py-0.5 rounded-full border ${statusStyle}`}
          >
            {match.status}
          </span>
        </div>

        {match.applyUrl && (
          <a
            href={match.applyUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="text-sm font-medium text-indigo-600 hover:text-indigo-800 transition"
          >
            Apply &rarr;
          </a>
        )}
      </div>
    </div>
  );
}
