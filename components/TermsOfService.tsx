
import React from 'react';
import { X, ShieldCheck } from 'lucide-react';

interface TermsOfServiceProps {
  isOpen: boolean;
  onClose: () => void;
}

const TermsOfService: React.FC<TermsOfServiceProps> = ({ isOpen, onClose }) => {
  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-[100] flex items-center justify-center bg-slate-950/95 backdrop-blur-sm animate-in fade-in duration-200">
      <div className="bg-slate-950 w-full h-full md:h-[90vh] md:w-[800px] md:rounded-2xl border border-slate-800 shadow-2xl flex flex-col relative overflow-hidden">
        {/* Header */}
        <div className="flex items-center justify-between px-6 py-4 border-b border-slate-800 bg-slate-950/90 backdrop-blur-md absolute top-0 left-0 right-0 z-10 md:rounded-t-2xl">
          <div className="flex items-center gap-3">
            <ShieldCheck className="w-5 h-5 text-indigo-400" />
            <h2 className="text-lg font-medium text-white">Terms & Conditions</h2>
          </div>
          <button 
            onClick={onClose}
            className="p-2 -mr-2 text-slate-400 hover:text-white rounded-full hover:bg-slate-800 transition-colors"
          >
            <X className="w-6 h-6" />
          </button>
        </div>

        {/* Content */}
        <div className="overflow-y-auto flex-1 p-6 md:p-10 pt-20 pb-24 scrollbar-thin scrollbar-thumb-slate-800 scrollbar-track-transparent">
          <div className="max-w-3xl mx-auto space-y-8 text-slate-300 text-sm leading-relaxed font-sans">
            
            <div>
              <h1 className="text-3xl font-bold text-white mb-2">Terms and Conditions</h1>
              <p className="text-slate-500 font-mono text-xs uppercase tracking-widest">Last Updated: January 8, 2026</p>
            </div>

            <div>
              <p className="mb-4">
                Welcome to Scope! Please read these Terms and Conditions ("Terms", "Terms of Service") carefully before using the Scope mobile application and website (collectively, the "Service") operated by Sangeeth ("us", "we", or "our").
              </p>
              <p>
                By accessing or using the Service, you agree to be bound by these Terms. If you disagree with any part of the terms, you may not access the Service.
              </p>
            </div>

            <section>
              <h2 className="text-lg font-bold text-indigo-200 mb-3">1. Accounts and Eligibility</h2>
              <h3 className="text-white font-medium mb-2">1.1 Account Creation</h3>
              <p className="mb-3">
                To access certain features of the Service, you may be required to create an account using a valid email address. You are responsible for safeguarding your login credentials and for any activities or actions under your password.
              </p>
              <h3 className="text-white font-medium mb-2">1.2 Age Limitation</h3>
              <p>
                The Service is not intended for individuals under the age of 13. By using Scope, you verify that you are at least 13 years of age (or the age of digital consent in your country). We do not knowingly collect personal information from children under 13.
              </p>
            </section>

            <section>
              <h2 className="text-lg font-bold text-indigo-200 mb-3">2. The "Path to Mastery" (Gamification)</h2>
              <p className="mb-3">
                Scope utilizes a gamified system involving Experience Points (XP), Levels, Ranks (e.g., "Grandmaster"), and virtual Badges. By using the Service, you acknowledge and agree that:
              </p>
              <ul className="list-disc pl-5 space-y-2 text-slate-400">
                <li><strong className="text-slate-300">No Monetary Value:</strong> XP, Ranks, Badges, and other virtual rewards have no real-world monetary value, cannot be exchanged for cash, and do not constitute property of the user.</li>
                <li><strong className="text-slate-300">Seasonal Decay (The Reset Mechanic):</strong> Scope operates on a seasonal basis. At the start of each calendar month, your Level and/or Rank may automatically decrease. This is a deliberate core feature designed to encourage consistency, not a technical error or data loss. You are not entitled to a refund or restoration of XP lost during these seasonal resets.</li>
                <li><strong className="text-slate-300">Modifications:</strong> We reserve the right to modify the leveling logic, XP values, or achievement criteria at any time without notice to balance the application.</li>
              </ul>
            </section>

            <section>
              <h2 className="text-lg font-bold text-indigo-200 mb-3">3. Algorithmic Disclaimers (Metrics & Scores)</h2>
              <p className="mb-3">
                The Service employs proprietary algorithms to generate productivity metrics, including but not limited to "Activity Index," "Efficiency Score," and "Retention Meter."
              </p>
              <ul className="list-disc pl-5 space-y-2 text-slate-400">
                <li><strong className="text-slate-300">Estimations Only:</strong> These metrics are mathematical estimations based on your input patterns (e.g., Input/Output ratio, Session Duration). They are not scientifically verified psychological, medical, or academic assessments.</li>
                <li><strong className="text-slate-300">No Academic Guarantee:</strong> A "Green/Safe" status on the Retention Meter or a high Efficiency Score does not guarantee retention of material or success in academic exams. You should not rely solely on the App's indicators for academic planning.</li>
                <li><strong className="text-slate-300">Algorithm Changes:</strong> We may update the formulas for these metrics at any time. This may result in sudden fluctuations in your scores (e.g., an Activity Index drop). You acknowledge this is a natural part of the software's evolution.</li>
              </ul>
            </section>

            <section>
              <h2 className="text-lg font-bold text-indigo-200 mb-3">4. System Reliability and Data Sync</h2>
              <h3 className="text-white font-medium mb-2">4.1 Cloud Synchronization</h3>
              <p className="mb-2">Scope uses cloud services (Firebase) to synchronize your study data across multiple devices.</p>
              <ul className="list-disc pl-5 space-y-2 text-slate-400 mb-3">
                <li><strong className="text-slate-300">Offline Mode:</strong> Data entered while offline will only sync when an internet connection is restored. We are not responsible for data conflicts or loss caused by using multiple devices simultaneously without an active internet connection.</li>
                <li><strong className="text-slate-300">Data Integrity:</strong> While we strive for "Immortal Data," you are encouraged to maintain your own backups of critical academic schedules.</li>
              </ul>
              <h3 className="text-white font-medium mb-2">4.2 Timers and Notifications</h3>
              <ul className="list-disc pl-5 space-y-2 text-slate-400">
                <li><strong className="text-slate-300">Device Restrictions:</strong> You acknowledge that mobile operating systems (Android, iOS) may aggressively manage background processes to save battery life. This may cause the Focus Mode timer to stop or notifications to fail.</li>
                <li><strong className="text-slate-300">Disclaimer:</strong> Scope is not responsible for time management failures, missed study sessions, or missed deadlines caused by device-specific battery optimization settings or background process killing.</li>
              </ul>
            </section>

            <section>
              <h2 className="text-lg font-bold text-indigo-200 mb-3">5. User Content and Conduct</h2>
              <h3 className="text-white font-medium mb-2">5.1 User-Generated Content</h3>
              <p className="mb-3">
                You may input text and data into the Service, such as Subject Names, Task Descriptions, and Notes. You represent that you own or have the right to use this content. You agree not to input content that is offensive, illegal, defamatory, or infringes on the rights of others.
              </p>
              <h3 className="text-white font-medium mb-2">5.2 Prohibited Acts</h3>
              <p className="mb-2">You agree strictly to use Scope for personal productivity. You must not:</p>
              <ul className="list-disc pl-5 space-y-1 text-slate-400">
                <li>Reverse engineer, decompile, or attempt to derive the source code of the App.</li>
                <li>Manipulate the XP/Leveling system via scripts, bots, or technical exploits.</li>
                <li>Use the Service to harass others or upload malicious code.</li>
              </ul>
            </section>

            <section>
              <h2 className="text-lg font-bold text-indigo-200 mb-3">6. Easter Eggs and Hidden Features</h2>
              <p className="mb-3">
                The Service contains hidden features, visual rewards, and unlockable achievements known as "Easter Eggs."
              </p>
              <ul className="list-disc pl-5 space-y-2 text-slate-400">
                <li><strong className="text-slate-300">No Right to Access:</strong> These features are intended to be discovered via secret interactions. We are under no obligation to reveal the unlock criteria to any user.</li>
                <li><strong className="text-slate-300">Removal:</strong> We reserve the right to disable, change, or remove specific Easter Eggs at any time without notice, even if you have already unlocked them.</li>
              </ul>
            </section>

            <section>
              <h2 className="text-lg font-bold text-indigo-200 mb-3">7. Intellectual Property</h2>
              <p>
                The Service and its original content (including but not limited to the "Scope" brand, the "Path to Mastery" concept, logo, visual badge designs, and software code) are and will remain the exclusive property of Sangeeth Kamalasan. The Service is protected by copyright and other laws of India and foreign countries.
              </p>
            </section>

            <section>
              <h2 className="text-lg font-bold text-indigo-200 mb-3">8. Limitation of Liability</h2>
              <p className="mb-3">
                In no event shall Sangeeth, nor his directors, employees, partners, agents, suppliers, or affiliates, be liable for any indirect, incidental, special, consequential or punitive damages, including without limitation, loss of profits, data, use, goodwill, or other intangible losses, resulting from:
              </p>
              <ul className="list-disc pl-5 space-y-1 text-slate-400">
                <li>Your access to or use of or inability to access or use the Service;</li>
                <li>Any unauthorized access to or use of our secure servers and/or any and all personal information stored therein;</li>
                <li>Any bugs, viruses, or the like that may be transmitted to or through our Service.</li>
              </ul>
            </section>

            <section>
              <h2 className="text-lg font-bold text-indigo-200 mb-3">9. Disclaimer of Warranties</h2>
              <p>
                The Service is provided on an "AS IS" and "AS AVAILABLE" basis. The Service is provided without warranties of any kind, whether express or implied, including, but not limited to, implied warranties of merchantability, fitness for a particular purpose, non-infringement, or course of performance.
              </p>
            </section>

            <section>
              <h2 className="text-lg font-bold text-indigo-200 mb-3">10. Governing Law</h2>
              <p>
                These Terms shall be governed and construed in accordance with the laws of India, without regard to its conflict of law provisions.
              </p>
            </section>

            <section>
              <h2 className="text-lg font-bold text-indigo-200 mb-3">11. Changes to Terms</h2>
              <p>
                We reserve the right, at our sole discretion, to modify or replace these Terms at any time. By continuing to access or use our Service after those revisions become effective, you agree to be bound by the revised terms.
              </p>
            </section>

            <section>
              <h2 className="text-lg font-bold text-indigo-200 mb-3">12. Contact Us</h2>
              <p className="mb-2">If you have any questions about these Terms, please contact us at:</p>
              <a href="mailto:VotesTroller@gmail.com" className="text-indigo-400 hover:text-indigo-300 underline">VotesTroller@gmail.com</a>
            </section>

          </div>
        </div>
        
        {/* Footer Fade */}
        <div className="absolute bottom-0 left-0 right-0 h-12 bg-gradient-to-t from-slate-950 to-transparent pointer-events-none" />
      </div>
    </div>
  );
};

export default TermsOfService;
