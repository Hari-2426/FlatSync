import { useNavigate } from 'react-router-dom';
import { ArrowLeft } from 'lucide-react';
import { Button } from '../../../components/ui/Button';
import { useAppProfile } from '../../../context/AppProfileContext';
import { FEATURE_FLAGS } from '../../../config/featureFlags';
import {
  getDefaultAuthenticatedLabel,
  getDefaultAuthenticatedRoute,
} from '../../../utils/getDefaultAuthenticatedRoute';
import {
  AnimatedFlatmatesIcon,
  AnimatedHeartIcon,
  AnimatedListingsIcon,
  AnimatedListPlusIcon,
  AnimatedMessagesIcon,
  AnimatedMyFlatIcon,
  AnimatedNotificationIcon,
  AnimatedSearchIcon,
  AnimatedTasksIcon,
  AnimatedWalletIcon,
} from '../../../components/icons/AnimatedIcons';
import '../styles/placeholder.css';

function renderPlaceholderIcon(iconKey) {
  switch (iconKey) {
    case 'search': return <AnimatedSearchIcon size={24} hovered />;
    case 'flatmates': return <AnimatedFlatmatesIcon size={24} hovered />;
    case 'list-plus': return <AnimatedListPlusIcon size={24} hovered />;
    case 'listings': return <AnimatedListingsIcon size={24} hovered />;
    case 'saved': return <AnimatedHeartIcon size={24} active />;
    case 'messages': return <AnimatedMessagesIcon size={24} active />;
    case 'my-flat': return <AnimatedMyFlatIcon size={24} hovered />;
    case 'wallet': return <AnimatedWalletIcon size={24} hovered />;
    case 'tasks': return <AnimatedTasksIcon size={24} hovered />;
    case 'notifications': return <AnimatedNotificationIcon size={24} />;
    default: return <AnimatedMyFlatIcon size={24} hovered />;
  }
}

export function ModulePlaceholderPage({
  eyebrow = 'Coming soon',
  title,
  description,
  icon = 'my-flat',
  secondaryLabel = null,
  secondaryTo = null,
}) {
  const navigate = useNavigate();
  const { purposes } = useAppProfile();
  const homeRoute = getDefaultAuthenticatedRoute({ onboardingCompleted: true, purposes });
  const homeLabel = FEATURE_FLAGS.DASHBOARD_ENABLED
    ? 'Back to Dashboard'
    : getDefaultAuthenticatedLabel(purposes);

  return (
    <div className="ph-page">
      <section className="ph-card">
        <div className="ph-icon" aria-hidden="true">
          {renderPlaceholderIcon(icon)}
        </div>
        <span className="ph-eyebrow">{eyebrow}</span>
        <h1 className="ph-title">{title}</h1>
        <p className="ph-desc">{description}</p>
        <div className="ph-actions">
          <Button variant="primary" onClick={() => navigate(homeRoute)}>
            <ArrowLeft size={15} strokeWidth={2} />
            <span>{homeLabel}</span>
          </Button>
          {secondaryLabel && secondaryTo && (
            <Button variant="secondary" onClick={() => navigate(secondaryTo)}>
              {secondaryLabel}
            </Button>
          )}
        </div>
      </section>
    </div>
  );
}
