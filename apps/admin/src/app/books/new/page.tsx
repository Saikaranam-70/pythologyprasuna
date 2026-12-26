"use client";

import React, { useState } from "react";
import { useRouter } from "next/navigation";
import { useQuery } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import {
  Check,
  Upload,
  BookOpen,
  ArrowRight,
  ArrowLeft,
  ImagePlus,
  Loader2,
  X,
} from "lucide-react";
import { Button, Card, Input, Badge } from "@/components/ui/primitives";
import { useToast } from "@/components/ui/toast";
import { API_BASE, adminFetch, adminUpload } from "@/lib/api";

interface AdminCategoryOption {
  id: string;
  slug: string;
  name: string;
  status: string;
}

const bookSchema = z.object({
  title: z.string().min(2, "Book title is required."),
  slug: z.string().min(2, "URL slug is required."),
  subtitle: z.string().optional(),
  isbn: z.string().optional(),
  language: z.string().min(2),
  pageCount: z.coerce.number().int().positive().optional(),
  synopsis: z.string().min(10, "Synopsis must be at least 10 characters."),
  descriptionHtml: z.string().optional(),
  highlightsText: z.string().optional(),
  priceInr: z.coerce.number().positive("Price must be greater than 0."),
  discountPriceInr: z.coerce.number().nonnegative().optional(),
  format: z.enum(["EPUB", "PDF"]),
  googlePlayProductId: z.string().optional(),
  coverUrl: z.string().optional(),
  previewEnabled: z.boolean(),
  featured: z.boolean(),
  bestseller: z.boolean(),
  newRelease: z.boolean(),
  publishMode: z.enum(["DRAFT", "PUBLISHED", "SCHEDULED"]),
  scheduledPublishAt: z.string().optional(),
});

type BookFormValues = z.infer<typeof bookSchema>;

const STEPS = [
  "1. Metadata & Synopsis",
  "2. Pricing & Discovery",
  "3. Cover & Digital File",
  "4. Review & Publish",
];

function resolvePreviewSrc(url?: string): string | null {
  const trimmed = url?.trim();
  if (!trimmed) return null;
  if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed;
  const origin = API_BASE.replace(/\/api\/v1$/, "");
  return trimmed.startsWith("/") ? `${origin}${trimmed}` : `${origin}/${trimmed}`;
}

export default function NewBookWizardPage() {
  const router = useRouter();
  const toast = useToast();
  const [step, setStep] = useState(0);
  const [selectedCategoryIds, setSelectedCategoryIds] = useState<string[]>([]);
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [uploadingCover, setUploadingCover] = useState(false);
  const [coverFileName, setCoverFileName] = useState<string | null>(null);
  const [uploadProgress, setUploadProgress] = useState(0);
  const [submitError, setSubmitError] = useState<string | null>(null);

  const { data: categories = [] } = useQuery({
    queryKey: ["admin-categories"],
    queryFn: async () => (await adminFetch<AdminCategoryOption[]>("/admin/categories")).data ?? [],
  });

  const form = useForm({
    resolver: zodResolver(bookSchema),
    defaultValues: {
      title: "",
      slug: "",
      subtitle: "",
      isbn: "",
      language: "English",
      synopsis: "",
      descriptionHtml: "",
      highlightsText: "",
      priceInr: 499,
      format: "PDF" as const,
      googlePlayProductId: "",
      coverUrl: "",
      previewEnabled: false,
      featured: true,
      bestseller: false,
      newRelease: true,
      publishMode: "PUBLISHED" as const,
    },
  });

  const handleCoverFileSelect = async (file: File | null) => {
    if (!file) return;
    setUploadingCover(true);
    const fd = new FormData();
    fd.append("file", file);
    const res = await adminUpload<{ coverUrl: string; fileName: string }>(
      "/admin/books/cover-upload",
      fd
    );
    setUploadingCover(false);

    if (res.success && res.data) {
      form.setValue("coverUrl", res.data.coverUrl, { shouldDirty: true });
      setCoverFileName(file.name);
      toast.success("Cover image uploaded", "Ready to display across website and JSS app.");
    } else {
      toast.error("Cover upload failed", res.error?.message || "Check image format/size (max 5 MB).");
    }
  };

  const onSubmit = async (values: BookFormValues) => {
    setSubmitError(null);
    const parsedHighlights = (values.highlightsText || "")
      .split(/\r?\n/)
      .map((line) => line.trim())
      .filter(Boolean);

    const createdRes = await adminFetch<{ id: string }>("/admin/books", {
      method: "POST",
      body: JSON.stringify({
        title: values.title,
        slug: values.slug,
        subtitle: values.subtitle,
        categoryIds: selectedCategoryIds,
        isbn: values.isbn,
        language: values.language,
        pageCount: values.pageCount,
        synopsis: values.synopsis,
        descriptionHtml: values.descriptionHtml?.trim() || null,
        highlights: parsedHighlights,
        priceMinor: Math.round(values.priceInr * 100),
        discountPriceMinor: values.discountPriceInr
          ? Math.round(values.discountPriceInr * 100)
          : null,
        currency: "INR",
        format: values.format,
        googlePlayProductId: values.googlePlayProductId?.trim() || null,
        coverUrl: values.coverUrl?.trim() || null,
        previewEnabled: values.previewEnabled,
        featured: values.featured,
        bestseller: values.bestseller,
        newRelease: values.newRelease,
        status: values.publishMode,
        scheduledPublishAt:
          values.publishMode === "SCHEDULED" && values.scheduledPublishAt
            ? new Date(values.scheduledPublishAt).toISOString()
            : null,
      }),
    });

    if (!createdRes.success || !createdRes.data) {
      const msg = createdRes.error?.message || "Failed to save book record.";
      setSubmitError(msg);
      toast.error("Could not save book", msg);
      return;
    }

    const bookId = createdRes.data.id;

    if (selectedFile) {
      setUploadProgress(35);
      const fd = new FormData();
      fd.append("file", selectedFile);
      fd.append("format", values.format);
      const uploadRes = await adminUpload(`/admin/books/${bookId}/content-upload-direct`, fd);
      if (uploadRes.success) {
        setUploadProgress(100);
      } else {
        setUploadProgress(0);
        toast.error(
          "Book saved, but digital file upload failed",
          uploadRes.error?.message || "Please retry uploading the PDF/EPUB."
        );
        return;
      }
    }

    toast.success("Book published to catalog", `${values.title} has been saved.`);
    router.push("/books");
  };

  const onInvalid = () => {
    toast.error("Missing required fields", "Please check Title, Slug, Synopsis, and Price.");
  };

  const previewUrl = resolvePreviewSrc(form.watch("coverUrl"));

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      <div>
        <h1 className="font-serif text-3xl font-bold text-ink">
          Multi-Step Book Upload Workflow
        </h1>
        <p className="text-sm text-ink-secondary">
          Configure bibliographic metadata, pricing, upload a cover photo directly, attach EPUB/PDF content, and publish.
        </p>
      </div>

      {/* Stepper */}
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
        {STEPS.map((label, idx) => (
          <button
            key={label}
            type="button"
            onClick={() => setStep(idx)}
            className={`rounded-lg border px-3 py-2.5 text-left text-xs font-semibold transition-colors cursor-pointer ${
              idx === step
                ? "border-crimson bg-crimson text-white"
                : idx < step
                  ? "border-success/40 bg-success/10 text-success"
                  : "border-line bg-surface text-ink-muted"
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      <Card className="p-6 sm:p-8">
        <form onSubmit={form.handleSubmit(onSubmit, onInvalid)} className="space-y-6" noValidate>
          {step === 0 && (
            <div className="space-y-4">
              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                    Book Title *
                  </label>
                  <Input
                    {...form.register("title")}
                    onChange={(e) => {
                      form.setValue("title", e.target.value);
                      if (!form.getValues("slug")) {
                        form.setValue(
                          "slug",
                          e.target.value
                            .toLowerCase()
                            .replace(/[^a-z0-9]+/g, "-")
                            .replace(/(^-|-$)/g, "")
                        );
                      }
                    }}
                  />
                  {form.formState.errors.title && (
                    <p className="mt-1 text-xs text-danger">{form.formState.errors.title.message}</p>
                  )}
                </div>
                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                    SEO Slug *
                  </label>
                  <Input {...form.register("slug")} />
                  {form.formState.errors.slug && (
                    <p className="mt-1 text-xs text-danger">{form.formState.errors.slug.message}</p>
                  )}
                </div>
              </div>

              <div className="grid gap-4 sm:grid-cols-3">
                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                    ISBN
                  </label>
                  <Input {...form.register("isbn")} placeholder="978-..." />
                </div>
                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                    Language
                  </label>
                  <Input {...form.register("language")} />
                </div>
                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                    Page Count
                  </label>
                  <Input type="number" {...form.register("pageCount")} />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                  Synopsis (Short Summary) *
                </label>
                <textarea
                  rows={3}
                  placeholder="Concise overview shown on catalog cards..."
                  {...form.register("synopsis")}
                  className="w-full rounded-md border border-line-strong bg-surface p-3 text-sm text-ink"
                />
                {form.formState.errors.synopsis && (
                  <p className="mt-1 text-xs text-danger">{form.formState.errors.synopsis.message}</p>
                )}
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                  Book Content &amp; Chapter Overview (Shown inside JSS App &amp; Website)
                </label>
                <textarea
                  rows={4}
                  placeholder="Write detailed chapters, topics covered, clinical learning value, and contents readers will see before purchasing..."
                  {...form.register("descriptionHtml")}
                  className="w-full rounded-md border border-line-strong bg-surface p-3 text-sm text-ink"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                  Key Study Highlights (One per line, optional)
                </label>
                <textarea
                  rows={3}
                  placeholder={"High-yield pathology correlations\nDiagrams & quick revision points\nClinical case discussions"}
                  {...form.register("highlightsText")}
                  className="w-full rounded-md border border-line-strong bg-surface p-3 text-sm text-ink"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-2">
                  Select Book Category / Categories
                </label>
                {categories.length === 0 ? (
                  <p className="text-xs text-ink-muted">
                    No active categories found yet — add categories under Categories first if needed.
                  </p>
                ) : (
                  <div className="flex flex-wrap gap-2">
                    {categories.map((cat) => {
                      const active = selectedCategoryIds.includes(cat.id);
                      return (
                        <button
                          key={cat.id}
                          type="button"
                          onClick={() =>
                            setSelectedCategoryIds((prev) =>
                              active ? prev.filter((id) => id !== cat.id) : [...prev, cat.id]
                            )
                          }
                          className={`inline-flex items-center gap-1.5 rounded-full border px-3.5 py-1.5 text-xs font-semibold transition-colors cursor-pointer ${
                            active
                              ? "border-crimson bg-crimson text-white"
                              : "border-line-strong bg-canvas text-ink hover:border-crimson/50"
                          }`}
                        >
                          {active && <Check className="h-3.5 w-3.5" />}
                          {cat.name}
                        </button>
                      );
                    })}
                  </div>
                )}
              </div>
            </div>
          )}

          {step === 1 && (
            <div className="space-y-4">
              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                    Price (INR) *
                  </label>
                  <Input type="number" {...form.register("priceInr")} />
                </div>
                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                    Discounted Price (INR, optional)
                  </label>
                  <Input type="number" {...form.register("discountPriceInr")} />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                  Google Play Product ID / SKU (optional)
                </label>
                <Input
                  placeholder="Auto-generated e.g. kqm_book_clinical_hematology"
                  {...form.register("googlePlayProductId")}
                />
                <p className="mt-1 text-[11px] text-ink-muted">
                  Leave blank to auto-generate (<code>kqm_book_&lt;slug&gt;</code>), or match your Play Console Managed Product ID.
                </p>
              </div>

              <div className="grid gap-3 sm:grid-cols-2 pt-2">
                {(
                  [
                    ["featured", "Featured on Homepage"],
                    ["bestseller", "Mark as Bestseller"],
                    ["newRelease", "Mark as New Release"],
                    ["previewEnabled", "Enable Sample Preview"],
                  ] as const
                ).map(([field, label]) => (
                  <label
                    key={field}
                    className="flex items-center gap-2.5 rounded-lg border border-line bg-canvas p-3 text-sm cursor-pointer"
                  >
                    <input type="checkbox" {...form.register(field)} className="h-4 w-4 accent-crimson" />
                    <span>{label}</span>
                  </label>
                ))}
              </div>
            </div>
          )}

          {step === 2 && (
            <div className="space-y-5">
              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                  Digital Edition Format
                </label>
                <select
                  {...form.register("format")}
                  className="h-10 w-full rounded-md border border-line-strong bg-surface px-3 text-sm"
                >
                  <option value="PDF">PDF (Fixed-Layout Illustrated Edition)</option>
                  <option value="EPUB">EPUB (Reflowable Academic Edition)</option>
                </select>
              </div>

              {/* Direct Cover Photo Upload + Optional Cover URL */}
              <div className="rounded-xl border border-line bg-canvas p-5 space-y-4">
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                  <div>
                    <p className="text-sm font-semibold text-ink">Book Cover Photo</p>
                    <p className="text-xs text-ink-muted">
                      Upload a cover image directly (PNG, JPG, WebP up to 5 MB), or paste an external URL below (optional).
                    </p>
                  </div>
                  <label className="inline-flex items-center gap-2 rounded-md bg-royal px-4 py-2 text-xs font-semibold text-white hover:opacity-90 cursor-pointer shrink-0">
                    {uploadingCover ? (
                      <>
                        <Loader2 className="h-4 w-4 animate-spin" /> Uploading Cover...
                      </>
                    ) : (
                      <>
                        <ImagePlus className="h-4 w-4" /> Upload Cover Photo
                      </>
                    )}
                    <input
                      type="file"
                      accept="image/png,image/jpeg,image/webp"
                      disabled={uploadingCover}
                      onChange={(e) => {
                        const file = e.target.files?.[0] ?? null;
                        void handleCoverFileSelect(file);
                        e.target.value = "";
                      }}
                      className="hidden"
                    />
                  </label>
                </div>

                {previewUrl && (
                  <div className="flex items-center gap-4 rounded-lg border border-line bg-surface p-3">
                    {/* eslint-disable-next-line @next/next/no-img-element */}
                    <img
                      src={previewUrl}
                      alt="Cover preview"
                      className="h-24 w-16 rounded object-cover border border-gold/40 bg-subtle shrink-0"
                    />
                    <div className="flex-1 min-w-0 space-y-1">
                      <p className="text-xs font-semibold text-ink truncate">
                        {coverFileName || "Cover image linked"}
                      </p>
                      <p className="text-[11px] text-ink-muted truncate">{form.watch("coverUrl")}</p>
                    </div>
                    <Button
                      type="button"
                      variant="ghost"
                      size="sm"
                      onClick={() => {
                        form.setValue("coverUrl", "");
                        setCoverFileName(null);
                      }}
                    >
                      <X className="h-4 w-4" /> Remove
                    </Button>
                  </div>
                )}

                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                    Cover Image URL (Optional)
                  </label>
                  <Input
                    {...form.register("coverUrl")}
                    placeholder="https://... or auto-filled after cover upload"
                  />
                </div>
              </div>

              <div className="rounded-xl border-2 border-dashed border-line-strong bg-canvas p-6 text-center space-y-3">
                <Upload className="mx-auto h-8 w-8 text-crimson" />
                <p className="text-sm font-medium text-ink">
                  Select Master EPUB or PDF File (Stored Securely for JSS App Readers)
                </p>
                <p className="text-xs text-royal font-medium">
                  Automatic Branding: Uploaded PDFs automatically embed the Knowledge of Quantum Medicine logo softly behind every page without obscuring text.
                </p>
                <input
                  type="file"
                  accept=".epub,.pdf"
                  onChange={(e) => setSelectedFile(e.target.files?.[0] ?? null)}
                  className="text-xs text-ink-secondary"
                />
                {selectedFile && (
                  <Badge variant="royal">
                    {selectedFile.name} ({Math.round(selectedFile.size / 1024)} KB)
                  </Badge>
                )}
                {uploadProgress > 0 && (
                  <div className="space-y-1">
                    <div className="w-full bg-subtle rounded-full h-2 overflow-hidden">
                      <div
                        className="bg-crimson h-full transition-all duration-300"
                        style={{ width: `${uploadProgress}%` }}
                      />
                    </div>
                    <p className="text-xs text-ink-muted">Uploading digital edition ({uploadProgress}%)</p>
                  </div>
                )}
              </div>
            </div>
          )}

          {step === 3 && (
            <div className="space-y-4">
              <div className="rounded-lg border border-line bg-canvas p-4 flex items-center gap-4 text-sm">
                {previewUrl && (
                  // eslint-disable-next-line @next/next/no-img-element
                  <img
                    src={previewUrl}
                    alt="Cover preview"
                    className="h-16 w-12 rounded object-cover border border-gold/40 shrink-0"
                  />
                )}
                <div className="space-y-1">
                  <div className="flex items-center gap-2 font-serif font-bold text-ink">
                    <BookOpen className="h-4 w-4 text-crimson" />
                    <span>{form.watch("title") || "Untitled Edition"}</span>
                  </div>
                  <p className="text-xs text-ink-secondary">
                    Format: {form.watch("format")} &bull; Price: &#8377;{String(form.watch("priceInr") ?? "")}
                    {selectedFile ? ` • File: ${selectedFile.name}` : ""}
                  </p>
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                  Publishing Status
                </label>
                <select
                  {...form.register("publishMode")}
                  className="h-10 w-full rounded-md border border-line-strong bg-surface px-3 text-sm"
                >
                  <option value="DRAFT">Save as Draft</option>
                  <option value="PUBLISHED">Publish Immediately</option>
                  <option value="SCHEDULED">Schedule Publishing</option>
                </select>
              </div>

              {form.watch("publishMode") === "SCHEDULED" && (
                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                    Scheduled Release Date &amp; Time
                  </label>
                  <Input type="datetime-local" {...form.register("scheduledPublishAt")} />
                </div>
              )}

              {submitError && (
                <p className="text-xs text-danger font-medium">{submitError}</p>
              )}
            </div>
          )}

          <div className="flex items-center justify-between border-t border-line pt-4">
            <Button
              type="button"
              variant="outline"
              onClick={() => setStep((s) => Math.max(0, s - 1))}
              disabled={step === 0 || form.formState.isSubmitting}
            >
              <ArrowLeft className="h-4 w-4" /> Previous
            </Button>

            {step < STEPS.length - 1 ? (
              <Button
                type="button"
                variant="primary"
                onClick={() => setStep((s) => Math.min(STEPS.length - 1, s + 1))}
              >
                Next Step <ArrowRight className="h-4 w-4" />
              </Button>
            ) : (
              <Button
                type="submit"
                variant="primary"
                loading={form.formState.isSubmitting}
                loadingText="Saving & Uploading..."
              >
                <Check className="h-4 w-4" /> Save &amp; Confirm Book
              </Button>
            )}
          </div>
        </form>
      </Card>
    </div>
  );
}
