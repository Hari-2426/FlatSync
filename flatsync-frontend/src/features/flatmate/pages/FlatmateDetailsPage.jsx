import { useNavigate, useParams } from 'react-router-dom';
import { FlatmateProfileModal } from '../components/FlatmateProfileModal';
import '../styles/flatmate.css';
import '../styles/flatmateCard.css';
import '../styles/flatmateProfile.css';
import '../styles/connections.css';

export function FlatmateDetailsPage() {
  const { profileId } = useParams();
  const navigate = useNavigate();

  return (
    <div className="fm-page">
      <FlatmateProfileModal
        profileId={profileId}
        onClose={() => navigate('/find-flatmate', { replace: true })}
        onBlocked={() => navigate('/find-flatmate', { replace: true })}
      />
    </div>
  );
}
