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

function formatSalaryRange(min, max) {
  if (min == null && max == null) return "Not provided";
  const fmt = (n) => `₹${Number(n).toLocaleString("en-IN")}`;
  if (min != null && max != null) return `${fmt(min)} - ${fmt(max)}`;
  return fmt(min ?? max);
}

function formatExperience(years) {
  if (years == null) return "Not provided";
  if (years === 0) return "Fresher / 0 yrs";
  return `${years}+ yrs`;
}

const BADGE_BASE =
  "text-[10px] font-medium px-2 py-0.5 rounded-full border";
const BADGE_STYLES = {
  match: "bg-green-50 text-green-700 border-green-200",
  neutral: "bg-gray-50 text-gray-500 border-gray-200",
  miss: "bg-red-50 text-red-600 border-red-200",
};

// Rendered in priority order (experience > role > skills > salary > location) to make the
// ranking's logic visible, not just the final number. Criteria the user hasn't set a
// preference for are omitted rather than shown as a miss.
function BreakdownBadges({ breakdown }) {
  if (!breakdown) return null;
  const badges = [];

  if (breakdown.experienceFit && breakdown.experienceFit !== "UNKNOWN") {
    badges.push(
      breakdown.experienceFit === "MEETS"
        ? { key: "exp", label: "✓ Experience", style: "match" }
        : { key: "exp", label: "✗ Experience", style: "miss" },
    );
  }

  if (breakdown.roleMatch != null) {
    badges.push(
      breakdown.roleMatch
        ? { key: "role", label: "✓ Role", style: "match" }
        : { key: "role", label: "✗ Role", style: "miss" },
    );
  }

  if (breakdown.skillMatchPercent != null) {
    badges.push({
      key: "skills",
      label: `Skills ${breakdown.skillMatchPercent}%`,
      style: breakdown.skillMatchPercent >= 50 ? "match" : "neutral",
    });
  }

  if (breakdown.salaryFit && breakdown.salaryFit !== "UNKNOWN") {
    badges.push(
      breakdown.salaryFit === "MEETS"
        ? { key: "salary", label: "✓ Salary", style: "match" }
        : { key: "salary", label: "✗ Salary", style: "miss" },
    );
  }

  if (breakdown.locationMatch != null) {
    badges.push(
      breakdown.locationMatch
        ? { key: "location", label: "✓ Location", style: "match" }
        : { key: "location", label: "✗ Location", style: "miss" },
    );
  }

  if (badges.length === 0) return null;

  return (
    <div className="flex flex-wrap gap-1.5">
      {badges.map((b) => (
        <span key={b.key} className={`${BADGE_BASE} ${BADGE_STYLES[b.style]}`}>
          {b.label}
        </span>
      ))}
    </div>
  );
}

const STATUS_OPTIONS = ["PENDING", "VIEWED", "APPLIED", "DISMISSED"];

export default function MatchCard({ match, onStatusChange }) {
  const statusStyle = STATUS_STYLES[match.status] || STATUS_STYLES.PENDING;

  function handleStatusSelect(e) {
    const newStatus = e.target.value;
    if (newStatus !== match.status) {
      onStatusChange?.(match.jobId, newStatus);
    }
  }

  function handleApplyClick() {
    // Applying is a strong enough signal to auto-update status, on top of the manual dropdown.
    if (match.status !== "APPLIED") {
      onStatusChange?.(match.jobId, "APPLIED");
    }
  }

  return (
    <div className="bg-white rounded-xl border border-gray-100 shadow-sm p-4 flex flex-col gap-2 hover:shadow-md transition">
      <div className="flex items-start justify-between gap-3">
        <div>
          <h3 className="font-semibold text-gray-900">{match.title}</h3>
          <p className="text-sm text-gray-500">{match.companyName}</p>
        </div>
        <div className="shrink-0 flex flex-col items-end gap-0.5">
          <span
            title="Match score out of 100: weighted by skills, role, location, experience, and salary fit"
            className={`text-xs font-semibold px-2.5 py-1 rounded-full ${scoreColor(
              match.score,
            )}`}
          >
            {Math.round(match.score)}/100
          </span>
          <span className="text-[10px] text-gray-400">match score</span>
        </div>
      </div>

      <BreakdownBadges breakdown={match.breakdown} />

      <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-gray-500">
        <span>
          <span className="text-gray-400">Experience:</span>{" "}
          {formatExperience(match.minExperienceYears)}
        </span>
        <span>
          <span className="text-gray-400">Salary:</span>{" "}
          {formatSalaryRange(match.salaryMin, match.salaryMax)}
        </span>
      </div>

      <div className="flex items-center justify-between mt-1">
        <div className="flex items-center gap-2">
          {match.location && (
            <span className="text-xs text-gray-400">{match.location}</span>
          )}
          <select
            value={match.status}
            onChange={handleStatusSelect}
            title="Update this job's status"
            className={`text-xs font-medium pl-2 pr-6 py-0.5 rounded-full border cursor-pointer focus:outline-none focus:ring-2 focus:ring-indigo-300 ${statusStyle}`}
          >
            {STATUS_OPTIONS.map((status) => (
              <option key={status} value={status}>
                {status}
              </option>
            ))}
          </select>
        </div>

        {match.applyUrl && (
          <a
            href={match.applyUrl}
            target="_blank"
            rel="noopener noreferrer"
            onClick={handleApplyClick}
            className="text-sm font-medium text-indigo-600 hover:text-indigo-800 transition"
          >
            Apply &rarr;
          </a>
        )}
      </div>
    </div>
  );
}
