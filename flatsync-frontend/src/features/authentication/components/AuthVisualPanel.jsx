import { FlatSyncLogo } from '../../../assets/icons/FlatSyncLogo';
import { AUTH_VIEW_META } from '../utils/authUtils';

const allMetaEntries = Object.entries(AUTH_VIEW_META);

export function AuthVisualPanel({ activeView }) {
  const meta = AUTH_VIEW_META[activeView] || AUTH_VIEW_META.login;

  return (
    <aside className="auth-visual" aria-hidden="true">
      <div className="auth-visual__layers">
        {allMetaEntries.map(([key, item]) => (
          <img
            key={key}
            src={item.image}
            alt=""
            className={`auth-visual__img ${key === activeView ? 'is-active' : ''}`}
            loading="eager"
            decoding="async"
          />
        ))}
      </div>
      <div className="auth-visual__scrim" />

      <div className="auth-visual__top">
        <div className="auth-visual__brand">
          <FlatSyncLogo size={30} />
          <span className="auth-visual__wordmark">FlatSync</span>
        </div>
      </div>

      <div className="auth-visual__bottom">
        <div key={activeView} className="auth-visual__copy">
          <p className="auth-visual__eyebrow">{meta.eyebrow}</p>
          <h2 className="auth-visual__heading">
            {meta.line1}
            <em>{meta.line2}</em>
          </h2>
          <p className="auth-visual__caption">{meta.caption}</p>
        </div>
      </div>
    </aside>
  );
}
