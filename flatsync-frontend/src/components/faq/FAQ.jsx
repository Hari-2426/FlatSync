import { useState } from 'react';
import { Minus, Plus } from 'lucide-react';
import { faqData } from '../../data/faqData';
import { useScrollReveal } from '../../hooks/useScrollReveal';
import './FAQ.css';

export function FAQ() {
  const [openId, setOpenId] = useState(null);
  const [headerRef, headerVisible] = useScrollReveal();
  const [listRef, listVisible] = useScrollReveal();

  const toggleItem = (id) => {
    setOpenId((prev) => (prev === id ? null : id));
  };

  return (
    <section id="faqs" className="faq" aria-labelledby="faq-heading">
      <div className="section-container faq__grid">
        <header
          ref={headerRef}
          className={`faq__header reveal ${headerVisible ? 'is-visible' : ''}`}
        >
          <p className="section-eyebrow">FAQs</p>
          <h2 id="faq-heading" className="section-heading">
            Good to <em>know.</em>
          </h2>
        </header>

        <div
          ref={listRef}
          className={`faq__list reveal reveal-delay-1 ${listVisible ? 'is-visible' : ''}`}
        >
          {faqData.map((item) => {
            const isOpen = openId === item.id;
            const panelId = `faq-panel-${item.id}`;
            const triggerId = `faq-trigger-${item.id}`;

            return (
              <div
                key={item.id}
                className={`faq__item ${isOpen ? 'is-open' : ''}`}
              >
                <h3 className="faq__question-heading">
                  <button
                    id={triggerId}
                    type="button"
                    className="faq__trigger"
                    aria-expanded={isOpen}
                    aria-controls={panelId}
                    onClick={() => toggleItem(item.id)}
                  >
                    <span className="faq__question">{item.question}</span>
                    <span className="faq__icon" aria-hidden="true">
                      {isOpen ? (
                        <Minus size={18} strokeWidth={1.8} />
                      ) : (
                        <Plus size={18} strokeWidth={1.8} />
                      )}
                    </span>
                  </button>
                </h3>

                <div
                  id={panelId}
                  role="region"
                  aria-labelledby={triggerId}
                  className="faq__answer-wrap"
                >
                  <div className="faq__answer-inner">
                    <p className="faq__answer">{item.answer}</p>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      </div>
    </section>
  );
}
