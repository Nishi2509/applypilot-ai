"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { api, ApiError } from "@/lib/api";
import { getSession } from "@/lib/session";

type Preferences = {
  roles: string[];
  locations: string[];
  workModes: string[];
  experienceMin: number;
  experienceMax: number;
  manualApprovalRequired: boolean;
};
type Summary = {
  jobsDiscovered: number;
  jobsMatched: number;
  pendingApprovals: number;
  emailsSent: number;
  interviews: number;
  offers: number;
};

export default function Dashboard() {
  const [preferences, setPreferences] = useState<Preferences | null>(null);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState("");

  function refreshSummary() {
    if (!getSession()) return;
    setError("");
    void api<Summary>("/dashboard/summary").then(setSummary)
      .catch(e => setError(e instanceof ApiError ? e.message : "Could not load dashboard totals."));
  }

  useEffect(() => {
    if (getSession()) {
      void api<Preferences>("/users/preferences").then(setPreferences).catch(() => setPreferences(null));
      refreshSummary();
    }
  }, []);

  const configured = Boolean(preferences);
  const value = (key: keyof Summary) => summary ? summary[key] : "—";
  const hasActivity = summary && (summary.pendingApprovals > 0 || summary.emailsSent > 0);

  return <>
    <div className="topbar">
      <div><h1>Good job planning ahead</h1><p className="lede">Your approval-first application workspace.</p></div>
      <div className="action-group"><button className="button secondary" type="button" onClick={refreshSummary}>Refresh dashboard</button><Link className="button" href={configured ? "/jobs" : "/settings"}>{configured ? "Discover jobs" : "Set preferences"}</Link></div>
    </div>
    {error && <div className="message error">{error}</div>}
    <div className="metrics">
      <div className="card metric"><div className="metric-label">Jobs discovered</div><div className="metric-value">{value("jobsDiscovered")}</div><p className="metric-note">Saved opportunities from permitted sources.</p></div>
      <div className="card metric"><div className="metric-label">Pending approvals</div><div className="metric-value">{value("pendingApprovals")}</div><p className="metric-note">Email drafts awaiting your approval.</p></div>
      <div className="card metric"><div className="metric-label">Confirmed emails sent</div><div className="metric-value">{value("emailsSent")}</div><p className="metric-note">Messages with a recorded Gmail send.</p></div>
    </div>
    <section className="section">
      <div className="section-head"><h2>Your search setup</h2><Link className="text-link" href="/settings">Edit preferences</Link></div>
      <div className="card card-pad">
        {preferences ? <><span className="status ready">Preferences saved</span><p style={{ marginBottom: 0, color: "#475569" }}>Searching for <strong>{preferences.roles.slice(0, 2).join(" and ")}</strong> roles with {preferences.experienceMin}–{preferences.experienceMax} years of experience across {preferences.locations.length} preferred locations.</p></>
          : <div className="notice">Sign in and configure your preferences to tailor job discovery to you.</div>}
      </div>
    </section>
    <section className="section">
      <div className="section-head"><h2>Application activity</h2></div>
      {hasActivity ? <div className="card card-pad"><p>You have <strong>{summary.pendingApprovals}</strong> draft{summary.pendingApprovals === 1 ? "" : "s"} awaiting approval and <strong>{summary.emailsSent}</strong> confirmed email{summary.emailsSent === 1 ? "" : "s"} sent.</p><div className="action-group"><Link className="button secondary" href="/approvals">Review drafts</Link><Link className="button secondary" href="/applications">View applications</Link></div></div>
        : <div className="card empty"><div className="empty-icon">⌕</div><h2>No application email activity yet</h2><p>Drafts awaiting approval and confirmed sends will appear here.</p><Link className="button" href="/approvals">Go to Approval Center</Link></div>}
    </section>
  </>;
}
