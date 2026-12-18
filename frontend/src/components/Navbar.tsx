import { Link, useNavigate } from 'react-router-dom';
import { useQueryClient } from '@tanstack/react-query';
import { apiService } from '../services/api';
import { useCurrentUser } from '../hooks/useCurrentUser';

export default function Navbar() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  
  const { data: user } = useCurrentUser();
  
  const handleLogout = async () => {
    try {
      await apiService.logout();
    } finally {
      queryClient.clear();
    }
    navigate('/login');
  };
  
  return (
    <nav className="bg-white dark:bg-gray-800 shadow-md sticky top-0 z-50">
      <div className="container mx-auto px-4">
        <div className="flex items-center justify-between gap-3 h-16">
          <Link to="/" className="text-xl sm:text-2xl font-bold text-blue-600 shrink-0">
            SocialApp
          </Link>
          
          <div className="flex items-center gap-3 sm:gap-4 overflow-x-auto whitespace-nowrap text-sm sm:text-base">
            {user ? (
              <>
                <Link to="/" className="text-gray-700 dark:text-gray-300 hover:text-blue-600">
                  Home
                </Link>
                <Link to="/market" className="text-gray-700 dark:text-gray-300 hover:text-blue-600">
                  Market
                </Link>
                <Link to="/inbox" className="text-gray-700 dark:text-gray-300 hover:text-blue-600">
                  Inbox
                </Link>
                <Link to={`/profile/${user.id}`} className="text-gray-700 dark:text-gray-300 hover:text-blue-600">
                  Profile
                </Link>
                <button
                  onClick={handleLogout}
                  className="text-gray-700 dark:text-gray-300 hover:text-red-600"
                >
                  Logout
                </button>
              </>
            ) : (
              <>
                <Link to="/login" className="btn-primary">
                  Login
                </Link>
                <Link to="/register" className="text-gray-700 dark:text-gray-300 hover:text-blue-600">
                  Register
                </Link>
              </>
            )}
          </div>
        </div>
      </div>
    </nav>
  );
}
