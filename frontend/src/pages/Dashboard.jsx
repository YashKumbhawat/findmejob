import { useRef } from "react";
import { useNavigate } from "react-router-dom";
import { clearAuth, getEmail } from "../lib/auth";
import PreferencesPanel from "../components/PreferencesPanel";
import MatchesPanel from "../components/MatchesPanel";

export default function Dashboard() {
  const navigate = useNavigate();
  const matchesRef = useRef(null);

  function handleLogout() {
    clearAuth();
    navigate("/login");
  }

  return (
    <div className="min-h-screen bg-gray-50">
      <header className="bg-white border-b border-gray-100 px-6 py-4 flex items-center justify-between">
        <h1 className="text-xl font-bold text-indigo-600 tracking-tight">
          FindMeJob
        </h1>
        <div className="flex items-center gap-4">
          <span className="text-sm text-gray-500">{getEmail()}</span>
          <button
            type="button"
            onClick={handleLogout}
            className="text-sm font-medium text-gray-600 hover:text-red-600 border border-gray-200 hover:border-red-200 rounded-lg px-3 py-1.5 transition"
          >
            Logout
          </button>
        </div>
      </header>

      <main className="p-6">
        <div className="flex flex-col md:flex-row gap-6 items-start">
          <div className="w-full md:w-[30%]">
            <PreferencesPanel onSaved={() => matchesRef.current?.refresh()} />
          </div>
          <div className="w-full md:w-[70%]">
            <MatchesPanel ref={matchesRef} />
          </div>
        </div>
      </main>
    </div>
  );
}
