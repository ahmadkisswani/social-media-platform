import { Link, useNavigate } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { apiService } from '../services/api';
import { User } from '../types';

export default function Navbar() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  
  // TODO: Replace with actual user fetch from JWT/cookie
  const { data: user } = useQuery<User>({
    queryKey: ['currentUser'],
    queryFn: async () => {
      // This would typically come from a /auth/me endpoint
      // For now, return null if not logged in
      return null as any;
    },
  });
  
  const handleLogout = async () => {
    await apiService.logout();
    queryClient.clear();
    navigate('/login');
  };
  
  return (
    <nav className="bg-white dark:bg-gray-800 shadow-md sticky top-0 z-50">
      <div className="container mx-auto px-4">
        <div className="flex items-center justify-between h-16">
          <Link to="/" className="text-2xl font-bold text-blue-600">
            SocialApp
          </Link>
          
          <div className="flex items-center space-x-4">
            {user ? (
              <>
                <Link to="/" className="text-gray-700 dark:text-gray-300 hover:text-blue-600">
                  Home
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
