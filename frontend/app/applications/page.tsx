"use client";

import { useEffect, useState, type FormEvent } from "react";
import { api, apiBlob, ApiError } from "@/lib/api";
import { getSession } from "@/lib/session";
import { EmptyState } from "@/components/EmptyState";

type TrackingStatus = "APPLIED" | "INTERVIEW" | "REJECTED" | "SUCCESS";
type Status = TrackingStatus | "SENT";
type Application = { id: string; companyName: string | null; position: string; location: string | null; status: Status; appliedVia: string; hrEmail: string | null; hrPhone: string | null; manualEntry: boolean; appliedAt: string; createdAt: string; updatedAt: string };
const statuses: TrackingStatus[] = ["APPLIED", "INTERVIEW", "REJECTED", "SUCCESS"];
const emptyForm = { companyName: "", position: "", location: "", appliedVia: "", hrEmail: "", hrPhone: "", status: "APPLIED" as TrackingStatus };

export default function Applications() {
  const [applications, setApplications] = useState<Application[]>([]);
  const [form, setForm] = useState(emptyForm);
  const [saving, setSaving] = useState(false);
  const [loading, setLoading] = useState(true);
  const [exporting, setExporting] = useState(false);
  const [editingPlatformId, setEditingPlatformId] = useState<string | null>(null);
  const [platformInput, setPlatformInput] = useState("");
  const [savingPlatform, setSavingPlatform] = useState(false);
  const [editingContactId, setEditingContactId] = useState<string | null>(null);
  const [contactEmailInput, setContactEmailInput] = useState("");
  const [contactPhoneInput, setContactPhoneInput] = useState("");
  const [savingContact, setSavingContact] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const load = () => { if (!getSession()) { setLoading(false); return; } api<Application[]>("/applications").then(setApplications).catch(() => setApplications([])).finally(() => setLoading(false)); };
  useEffect(load, []);
  async function submit(event: FormEvent) {
    event.preventDefault(); setSaving(true); setMessage(""); setError("");
    try { const record = await api<Application>("/applications/manual", { method: "POST", body: JSON.stringify(form) }); setApplications(current => [record, ...current]); setForm(emptyForm); setMessage("Manual application saved."); }
    catch (e) { setError(e instanceof ApiError ? e.message : "Could not save the application."); }
    finally { setSaving(false); }
  }
  async function updateStatus(id: string, status: TrackingStatus) {
    setError("");
    try { const updated = await api<Application>(`/applications/${id}/status`, { method: "PATCH", body: JSON.stringify({ status }) }); setApplications(current => current.map(item => item.id === id ? updated : item)); }
    catch (e) { setError(e instanceof ApiError ? e.message : "Could not update the application status."); }
  }
  async function saveAppliedVia(event: FormEvent, id: string) {
    event.preventDefault(); setSavingPlatform(true); setError(""); setMessage("");
    try {
      const updated = await api<Application>(`/applications/${id}/applied-via`, { method: "PATCH", body: JSON.stringify({ appliedVia: platformInput }) });
      setApplications(current => current.map(item => item.id === id ? updated : item));
      setEditingPlatformId(null);
      setMessage("Application platform updated.");
    } catch (e) { setError(e instanceof ApiError ? e.message : "Could not update the application platform."); }
    finally { setSavingPlatform(false); }
  }
  async function saveHrContact(id: string) {
    setSavingContact(true); setError(""); setMessage("");
    try {
      const updated = await api<Application>(`/applications/${id}/hr-contact`, { method: "PATCH", body: JSON.stringify({ hrEmail: contactEmailInput, hrPhone: contactPhoneInput }) });
      setApplications(current => current.map(item => item.id === id ? updated : item));
      setEditingContactId(null);
      setMessage("HR contact updated.");
    } catch (e) { setError(e instanceof ApiError ? e.message : "Could not update the HR contact."); }
    finally { setSavingContact(false); }
  }
  async function exportExcel() {
    setExporting(true); setError("");
    try {
      const file = await apiBlob("/applications/export.xlsx");
      const url = URL.createObjectURL(file);
      const link = document.createElement("a");
      link.href = url;
      link.download = "applications.xlsx";
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch (e) { setError(e instanceof ApiError ? e.message : "Could not export applications."); }
    finally { setExporting(false); }
  }
  if (loading) return <p className="lede">Loading your applications…</p>;
  if (!getSession()) return <><h1>Application Tracker</h1><p className="lede">Sign in to securely track applications you submit yourself.</p></>;
  return <>
    <div className="topbar"><div><h1>Application Tracker</h1><p className="lede">Keep a complete record of applications you submit manually or through ApplyPilot.</p></div><span className="status ready">Records are retained</span></div>
    {error && <div className="message error">{error}</div>}{message && <div className="message success">{message}</div>}
    <section className="card card-pad form-card">
      <h2>Add manual application</h2>
      <p className="lede">Use this after applying through a company portal, referral, or another job site.</p>
      <form onSubmit={submit} className="upload-form">
        <div className="form-grid">
          <div className="field"><label htmlFor="company-name">Company name</label><input id="company-name" required maxLength={255} value={form.companyName} onChange={e => setForm({ ...form, companyName: e.target.value })} placeholder="Company name" /></div>
          <div className="field"><label htmlFor="position">Position</label><input id="position" required maxLength={500} value={form.position} onChange={e => setForm({ ...form, position: e.target.value })} placeholder="Java Backend Developer" /></div>
          <div className="field"><label htmlFor="location">Location</label><input id="location" required maxLength={255} value={form.location} onChange={e => setForm({ ...form, location: e.target.value })} placeholder="Bangalore / Remote" /></div>
          <div className="field"><label htmlFor="applied-via">Applied via / platform</label><input id="applied-via" required maxLength={120} list="platform-suggestions" value={form.appliedVia} onChange={e => setForm({ ...form, appliedVia: e.target.value })} placeholder="LinkedIn, Naukri, company website, referral" /><datalist id="platform-suggestions"><option value="Company website" /><option value="LinkedIn" /><option value="Naukri" /><option value="Indeed" /><option value="Referral" /><option value="Email" /></datalist></div>
          <div className="field"><label htmlFor="hr-email">HR email (optional)</label><input id="hr-email" type="email" maxLength={320} value={form.hrEmail} onChange={e => setForm({ ...form, hrEmail: e.target.value })} placeholder="hr@company.com" /></div>
          <div className="field"><label htmlFor="hr-phone">HR phone (optional)</label><input id="hr-phone" type="tel" maxLength={50} value={form.hrPhone} onChange={e => setForm({ ...form, hrPhone: e.target.value })} placeholder="+91 98765 43210" /></div>
          <div className="field"><label htmlFor="status">Status</label><select id="status" value={form.status} onChange={e => setForm({ ...form, status: e.target.value as TrackingStatus })}>{statuses.map(status => <option key={status} value={status}>{label(status)}</option>)}</select></div>
        </div>
        <div className="form-actions"><button className="button" disabled={saving}>{saving ? "Saving…" : "Save application"}</button></div>
      </form>
    </section>
    <section className="section">
      <div className="section-head"><h2>All application records</h2><div className="action-group"><button className="text-button" onClick={load}>Refresh list</button><button className="button secondary" type="button" onClick={exportExcel} disabled={exporting}>{exporting ? "Exporting…" : "Export Excel"}</button></div></div>
      {applications.length ? <div className="card"><div style={{ overflowX: "auto" }}>
        <table className="data-table">
          <thead><tr>{["Company", "Position", "Location", "Applied via", "HR email", "HR phone", "Status", "Applied on"].map(title => <th key={title}>{title}</th>)}</tr></thead>
          <tbody>{applications.map(application => <tr key={application.id}>
            <td>{application.companyName ?? "—"}</td>
            <td><strong>{application.position}</strong></td>
            <td>{application.location ?? "—"}</td>
            <td>{editingPlatformId === application.id ? <form className="action-group" onSubmit={event => saveAppliedVia(event, application.id)}><input aria-label={`Applied via for ${application.position}`} required maxLength={120} list="platform-suggestions" value={platformInput} onChange={event => setPlatformInput(event.target.value)} /><button className="button secondary" disabled={savingPlatform}>Save</button><button className="text-button" type="button" onClick={() => setEditingPlatformId(null)} disabled={savingPlatform}>Cancel</button></form> : <div className="action-group"><span>{application.appliedVia}</span>{application.manualEntry && <button className="text-button" type="button" onClick={() => { setEditingPlatformId(application.id); setPlatformInput(application.appliedVia === "Not specified" ? "" : application.appliedVia); }}>Edit</button>}</div>}</td>
            <td>{editingContactId === application.id ? <input type="email" aria-label={`HR email for ${application.position}`} maxLength={320} disabled={!application.manualEntry} value={contactEmailInput} onChange={event => setContactEmailInput(event.target.value)} /> : application.hrEmail ? <a href={`mailto:${application.hrEmail}`}>{application.hrEmail}</a> : "—"}</td>
            <td>{editingContactId === application.id ? <div className="action-group"><input type="tel" aria-label={`HR phone for ${application.position}`} maxLength={50} value={contactPhoneInput} onChange={event => setContactPhoneInput(event.target.value)} /><button className="button secondary" type="button" disabled={savingContact} onClick={() => saveHrContact(application.id)}>Save</button><button className="text-button" type="button" disabled={savingContact} onClick={() => setEditingContactId(null)}>Cancel</button></div> : <div className="action-group"><span>{application.hrPhone ?? "—"}</span>{(application.manualEntry || application.hrEmail) && <button className="text-button" type="button" onClick={() => { setEditingContactId(application.id); setContactEmailInput(application.hrEmail ?? ""); setContactPhoneInput(application.hrPhone ?? ""); }}>Edit</button>}</div>}</td>
            <td><select aria-label={`Status for ${application.position}`} value={application.status} onChange={e => updateStatus(application.id, e.target.value as TrackingStatus)}>{application.status === "SENT" && <option value="SENT" disabled>Sent</option>}{statuses.map(status => <option key={status} value={status}>{label(status)}</option>)}</select></td>
            <td>{new Date(application.appliedAt).toLocaleDateString()}</td>
          </tr>)}</tbody>
        </table>
      </div></div> : <EmptyState icon="◷" title="No applications tracked">Save the applications you submit manually above. Each status change is recorded in the application history.</EmptyState>}
    </section>
  </>;
}
function label(status: Status) { return status.charAt(0) + status.slice(1).toLowerCase(); }
