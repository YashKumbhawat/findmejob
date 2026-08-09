import { useState } from "react";

export default function SkillChipInput({ skills, onChange, max, placeholder = "e.g. React" }) {
  const [draft, setDraft] = useState("");
  const atLimit = typeof max === "number" && skills.length >= max;

  function addSkill(rawValue) {
    const value = rawValue.trim();
    if (!value || atLimit) return;
    if (skills.some((s) => s.toLowerCase() === value.toLowerCase())) {
      setDraft("");
      return;
    }
    onChange([...skills, value]);
    setDraft("");
  }

  function removeSkill(skill) {
    onChange(skills.filter((s) => s !== skill));
  }

  function handleKeyDown(e) {
    if (e.key === "Enter" || e.key === ",") {
      e.preventDefault();
      addSkill(draft);
    }
  }

  return (
    <div>
      <div className="flex gap-2">
        <input
          type="text"
          value={draft}
          onChange={(e) => setDraft(e.target.value)}
          onKeyDown={handleKeyDown}
          placeholder={atLimit ? `Max ${max} reached` : placeholder}
          disabled={atLimit}
          className="flex-1 rounded-lg border border-gray-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:border-indigo-500 disabled:bg-gray-50 disabled:text-gray-400"
        />
        <button
          type="button"
          onClick={() => addSkill(draft)}
          disabled={atLimit}
          className="px-3 rounded-lg bg-indigo-50 text-indigo-600 hover:bg-indigo-100 text-sm font-medium transition disabled:opacity-50 disabled:cursor-not-allowed"
        >
          +
        </button>
      </div>

      {typeof max === "number" && (
        <p className="text-xs text-gray-400 mt-1">
          {skills.length}/{max} selected
        </p>
      )}

      {skills.length > 0 && (
        <div className="flex flex-wrap gap-2 mt-3">
          {skills.map((skill) => (
            <span
              key={skill}
              className="inline-flex items-center gap-1 bg-indigo-50 text-indigo-700 text-xs font-medium pl-2.5 pr-1.5 py-1 rounded-full"
            >
              {skill}
              <button
                type="button"
                onClick={() => removeSkill(skill)}
                className="text-indigo-400 hover:text-indigo-700 rounded-full w-4 h-4 flex items-center justify-center"
                aria-label={`Remove ${skill}`}
              >
                &times;
              </button>
            </span>
          ))}
        </div>
      )}
    </div>
  );
}
