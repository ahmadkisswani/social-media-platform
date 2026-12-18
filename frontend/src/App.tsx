import { Routes, Route, Navigate } from 'react-router-dom';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import FeedPage from './pages/FeedPage';
import ProfilePage from './pages/ProfilePage';
import MarketPage from './pages/market/MarketPage';
import ListingDetailPage from './pages/market/ListingDetailPage';
import NewListingPage from './pages/market/NewListingPage';
import InboxPage from './pages/market/InboxPage';
import ThreadPage from './pages/market/ThreadPage';
import Navbar from './components/Navbar';
import { useCurrentUser } from './hooks/useCurrentUser';

function App() {
  const { data: user, isLoading } = useCurrentUser();

  if (isLoading) {
    return <div className="min-h-screen flex items-center justify-center">Loading...</div>;
  }

  const requireUser = (page: JSX.Element) => (user ? page : <Navigate to="/login" replace />);

  return (
    <div className="min-h-screen bg-gray-100 dark:bg-gray-900">
      <Navbar />
      <main className="container mx-auto px-4 py-8">
        <Routes>
          <Route path="/login" element={user ? <Navigate to="/" replace /> : <LoginPage />} />
          <Route path="/register" element={user ? <Navigate to="/" replace /> : <RegisterPage />} />
          <Route path="/" element={requireUser(<FeedPage />)} />
          <Route path="/profile/:id" element={requireUser(<ProfilePage />)} />
          <Route path="/market" element={requireUser(<MarketPage />)} />
          <Route path="/market/new" element={requireUser(<NewListingPage />)} />
          <Route path="/market/:id" element={requireUser(<ListingDetailPage />)} />
          <Route path="/inbox" element={requireUser(<InboxPage />)} />
          <Route path="/inbox/:id" element={requireUser(<ThreadPage />)} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
    </div>
  );
}

export default App;
