import { useEffect, useState, useRef } from "react";
import { api } from "../lib/api";
import SkillChipInput from "./SkillChipInput";

const EMPTY_FORM = {
  preferredRole: "",
  preferredLocation: "",
  minExperience: "",
  salaryExpectation: "",
  skills: [],
};

export default function PreferencesPanel({ onSaved }) {
  const [form, setForm] = useState(EMPTY_FORM);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [saveSuccess, setSaveSuccess] = useState(false);
  const [error, setError] = useState("");

  const [uploading, setUploading] = useState(false);
  const [uploadError, setUploadError] = useState("");
  const [suggestedSkills, setSuggestedSkills] = useState([]);
  const fileInputRef = useRef(null);

  useEffect(() => {
    let cancelled = false;
    async function loadPreferences() {
      try {
        const prefs = await api.getPreferences();
        if (cancelled) return;
        setForm({
          preferredRole: prefs?.preferredRole || "",
          preferredLocation: prefs?.preferredLocation || "",
          minExperience:
            prefs?.minExperience === null || prefs?.minExperience === undefined
              ? ""
              : prefs.minExperience,
          salaryExpectation:
            prefs?.salaryExpectation === null || prefs?.salaryExpectation === undefined
              ? ""
              : prefs.salaryExpectation,
          skills: prefs?.skills || [],
        });
      } catch (err) {
        if (!cancelled) {
          // 404 just means the user hasn't set preferences yet — show an empty form, not an error.
          if (err.status !== 404) {
            setError(err.message || "Failed to load preferences.");
          }
        }
      } finally {
        if (!cancelled) setLoading(false);
      }
    }
    loadPreferences();
    return () => {
      cancelled = true;
    };
  }, []);

  function updateField(field, value) {
    setForm((prev) => ({ ...prev, [field]: value }));
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setSaving(true);
    setError("");
    setSaveSuccess(false);
    try {
      const payload = {
        preferredRole: form.preferredRole,
        preferredLocation: form.preferredLocation,
        minExperience: form.minExperience === "" ? 0 : Number(form.minExperience),
        salaryExpectation:
          form.salaryExpectation === "" ? 0 : Number(form.salaryExpectation),
        skills: form.skills,
      };
      const saved = await api.savePreferences(payload);
      setForm({
        preferredRole: saved?.preferredRole || "",
        preferredLocation: saved?.preferredLocation || "",
        minExperience:
          saved?.minExperience === null || saved?.minExperience === undefined
            ? ""
            : saved.minExperience,
        salaryExpectation:
          saved?.salaryExpectation === null || saved?.salaryExpectation === undefined
            ? ""
            : saved.salaryExpectation,
        skills: saved?.skills || [],
      });
      setSaveSuccess(true);
      setTimeout(() => setSaveSuccess(false), 2500);
      onSaved?.();
    } catch (err) {
      setError(err.message || "Failed to save preferences.");
    } finally {
      setSaving(false);
    }
  }

  async function handleFileChange(e) {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploading(true);
    setUploadError("");
    setSuggestedSkills([]);
    try {
      const result = await api.uploadResume(file);
      setSuggestedSkills(result?.suggestedSkills || []);
    } catch (err) {
      setUploadError(err.message || "Failed to analyze resume.");
    } finally {
      setUploading(false);
      if (fileInputRef.current) fileInputRef.current.value = "";
    }
  }

  function addSuggestedSkill(skill) {
    setForm((prev) => {
      if (prev.skills.some((s) => s.toLowerCase() === skill.toLowerCase())) {
        return prev;
      }
      return { ...prev, skills: [...prev.skills, skill] };
    });
    setSuggestedSkills((prev) => prev.filter((s) => s !== skill));
  }

  if (loading) {
    return (
      <div className="bg-white/60 rounded-2xl border border-gray-100 shadow-sm p-5 h-full">
        <h2 className="text-lg font-semibold text-gray-800 mb-4">Preferences</h2>
        <div className="space-y-3 animate-pulse">
          <div className="h-9 bg-gray-100 rounded-lg" />
          <div className="h-9 bg-gray-100 rounded-lg" />
          <div className="h-9 bg-gray-100 rounded-lg" />
          <div className="h-9 bg-gray-100 rounded-lg" />
        </div>
      </div>
    );
  }

  return (
    <div className="bg-white/60 rounded-2xl border border-gray-100 shadow-sm p-5 h-full">
      <h2 className="text-lg font-semibold text-gray-800 mb-4">Preferences</h2>

      <form onSubmit={handleSubmit} className="space-y-4">
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">
            Preferred Role
          </label>
          <input
            type="text"
            value={form.preferredRole}
            onChange={(e) => updateField("preferredRole", e.target.value)}
            placeholder="e.g. Backend Engineer"
            className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:border-indigo-500"
          />
        </div>

        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">
            Preferred Location
          </label>
          <input
            type="text"
            value={form.preferredLocation}
            onChange={(e) => updateField("preferredLocation", e.target.value)}
            placeholder="e.g. Remote / New York"
            className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:border-indigo-500"
          />
        </div>

        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">
              Min. Experience (yrs)
            </label>
            <input
              type="number"
              min="0"
              value={form.minExperience}
              onChange={(e) => updateField("minExperience", e.target.value)}
              className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:border-indigo-500"
            />
          </div>
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">
              Salary Expectation
            </label>
            <input
              type="number"
              min="0"
              value={form.salaryExpectation}
              onChange={(e) => updateField("salaryExpectation", e.target.value)}
              className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:border-indigo-500"
            />
          </div>
        </div>

        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">
            Skills
          </label>
          <SkillChipInput
            skills={form.skills}
            onChange={(skills) => updateField("skills", skills)}
          />
        </div>

        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">
            Resume (PDF)
          </label>
          <label className="flex items-center justify-center gap-2 cursor-pointer border-2 border-dashed border-gray-300 rounded-lg py-3 px-3 text-sm text-gray-500 hover:border-indigo-400 hover:text-indigo-600 transition">
            <span>{uploading ? "Analyzing resume..." : "Choose a PDF file"}</span>
            <input
              ref={fileInputRef}
              type="file"
              accept="application/pdf"
              className="hidden"
              onChange={handleFileChange}
              disabled={uploading}
            />
          </label>

          {uploadError && (
            <div className="text-sm text-red-600 bg-red-50 border border-red-100 rounded-lg px-3 py-2 mt-2">
              {uploadError}
            </div>
          )}

          {suggestedSkills.length > 0 && (
            <div className="mt-3">
              <p className="text-xs text-gray-500 mb-2">
                Suggested skills — click to add:
              </p>
              <div className="flex flex-wrap gap-2">
                {suggestedSkills.map((skill) => (
                  <button
                    type="button"
                    key={skill}
                    onClick={() => addSuggestedSkill(skill)}
                    className="text-xs font-medium bg-emerald-50 text-emerald-700 border border-emerald-200 px-2.5 py-1 rounded-full hover:bg-emerald-100 transition"
                  >
                    + {skill}
                  </button>
                ))}
              </div>
            </div>
          )}
        </div>

        {error && (
          <div className="text-sm text-red-600 bg-red-50 border border-red-100 rounded-lg px-3 py-2">
            {error}
          </div>
        )}

        <button
          type="submit"
          disabled={saving}
          className="w-full flex items-center justify-center gap-2 bg-indigo-600 hover:bg-indigo-700 disabled:opacity-60 disabled:cursor-not-allowed text-white font-medium rounded-lg py-2.5 text-sm transition"
        >
          {saving ? "Saving..." : saveSuccess ? "Saved ✓" : "Save Preferences"}
        </button>
      </form>
    </div>
  );
}
