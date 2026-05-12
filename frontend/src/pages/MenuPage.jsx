import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import RegisterBusinessForm from "../components/RegisterBusinessForm";
import BusinessList from "../components/BusinessList";
import EditBusinessForm from "../components/EditBusinessForm";

export default function MenuPage() {
  const { user, token, logout } = useAuth();
  const navigate = useNavigate();
  const [activeView, setActiveView] = useState(null);
  const [selectedBusiness, setSelectedBusiness] = useState(null);

  useEffect(() => {
    if (!token) {
      navigate("/");
    }
  }, [token, navigate]);

  const handleLogout = () => {
    logout();
    navigate("/");
  };

  if (!token) return null;

  return (
    <div className="flex min-h-screen bg-gray-50">
      {/* Sidebar */}
      <aside className="w-64 bg-white border-r border-gray-200 p-4 flex flex-col">
        <h2 className="text-xl font-bold text-gray-800 mb-6">TimeTag</h2>
        <nav className="flex flex-col gap-2">
          <button
            onClick={() => setActiveView("register")}
            className="text-left px-4 py-2 rounded-lg hover:bg-blue-50 text-gray-700 hover:text-blue-700 font-medium transition-colors"
          >
            Register Business
          </button>
          <button
            onClick={() => setActiveView("list")}
            className="text-left px-4 py-2 rounded-lg hover:bg-blue-50 text-gray-700 hover:text-blue-700 font-medium transition-colors"
          >
            My Businesses
          </button>
          <button
            onClick={() => setActiveView("edit")}
            disabled={!selectedBusiness}
            className={`text-left px-4 py-2 rounded-lg font-medium transition-colors ${
              selectedBusiness
                ? "hover:bg-blue-50 text-gray-700 hover:text-blue-700"
                : "text-gray-400 cursor-not-allowed"
            }`}
          >
            Edit Business
          </button>
        </nav>
      </aside>

      {/* Main content */}
      <div className="flex-1 flex flex-col">
        {/* Top bar */}
        <header className="flex items-center justify-end gap-3 px-6 py-3 bg-white border-b border-gray-200">
          {user && (
            <>
              <img
                src={user.picture}
                alt={user.name}
                className="w-8 h-8 rounded-full"
                referrerPolicy="no-referrer"
              />
              <span className="text-sm text-gray-700">{user.name}</span>
            </>
          )}
          <button
            onClick={handleLogout}
            className="ml-2 px-3 py-1 text-sm bg-gray-200 hover:bg-gray-300 rounded transition-colors"
          >
            Logout
          </button>
        </header>

        {/* Content area */}
        <main className="flex-1 p-6">
          {activeView === "register" && <RegisterBusinessForm />}
          {activeView === "list" && (
            <BusinessList
              ownerEmail={user.email}
              onSelectBusiness={(business) => {
                setSelectedBusiness(business);
                setActiveView("edit");
              }}
              onDeleteSuccess={() => {
                setSelectedBusiness(null);
                setActiveView("list");
              }}
            />
          )}
          {activeView === "edit" && (
            <EditBusinessForm
              business={selectedBusiness}
              ownerEmail={user.email}
              onSuccess={(updated) => setSelectedBusiness(updated)}
            />
          )}
          {!activeView && (
            <p className="text-gray-500">Select an option from the sidebar.</p>
          )}
        </main>
      </div>
    </div>
  );
}
