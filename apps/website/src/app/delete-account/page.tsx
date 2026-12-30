import { BRAND } from "@/lib/brand";

export const metadata = { title: "Delete your JSS account and data", alternates: { canonical: "/delete-account" } };

export default function DeleteAccountPage() {
  return (
    <main className="mx-auto max-w-3xl px-5 py-14 space-y-6 leading-relaxed">
      <p className="text-royal font-semibold">{BRAND.shortName} · JSS</p>
      <h1 className="font-serif text-3xl font-bold">Delete your JSS account and data</h1>
      <p>You can request deletion without installing JSS. Email us from your registered address with the subject “Delete my JSS account”. We may ask you to verify ownership. Never send a password, payment details or verification code.</p>
      <a className="inline-block rounded-lg bg-royal px-5 py-3 text-white" href={`mailto:${BRAND.supportEmail}?subject=Delete%20my%20JSS%20account`}>Email {BRAND.supportEmail}</a>
      <p>In JSS, open Profile, choose Account &amp; Data Deletion, check the confirmation box and submit your request.</p>
      <h2 className="font-serif text-2xl font-bold">What happens next</h2>
      <p>After verifying your request we aim to complete deletion within seven business days. This permanently removes your account, profile, device links, access to purchased books, reviews, reading progress, wishlist and account notifications. We retain payment and invoice records for the period required by tax and accounting laws.</p>
      <p>Sign out on each device or clear app storage to erase local notes, bookmarks and downloads. Save any notes you need before submitting your request.</p>
      <a href="/privacy-policy" className="underline">Read the privacy policy</a>
    </main>
  );
}
