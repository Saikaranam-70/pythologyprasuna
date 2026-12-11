import Image from "next/image";

export function HeroVisuals() {
  return (
    <div
      aria-hidden="true"
      className="pointer-events-none absolute inset-0 overflow-hidden select-none"
    >
      {/* Supplied Dark Navy Medical Technology Background */}
      <Image
        src="/assets/hero/hero-bg.jpg"
        alt=""
        fill
        priority
        sizes="100vw"
        className="object-cover object-center"
      />

      {/* Left-side deep navy gradient veil so editorial white/gold text pops sharply */}
      <div className="absolute inset-0 bg-[radial-gradient(ellipse_at_24%_44%,rgba(4,10,34,0.78)_0%,rgba(4,10,34,0.44)_52%,rgba(4,10,34,0.22)_100%)]" />
      <div className="absolute inset-x-0 top-0 h-20 bg-gradient-to-b from-[#040A20]/70 to-transparent" />

      {/* Far-left Microscope peeking cleanly from left viewport edge without covering copy */}
      <div className="hidden lg:block absolute -left-[78px] xl:-left-[74px] 2xl:-left-[54px] top-[56px] xl:top-[44px] w-[170px] xl:w-[210px] 2xl:w-[235px] z-[4]">
        <Image
          src="/assets/hero/microscope.png"
          alt=""
          width={1024}
          height={682}
          priority
          className="h-auto w-full object-contain drop-shadow-[0_14px_30px_rgba(37,99,235,0.4)]"
        />
      </div>

      {/* Center-right Glowing DNA Helix behind showcase books */}
      <div className="hidden md:block absolute left-[43%] lg:left-[44%] top-[6%] w-[210px] lg:w-[265px] xl:w-[325px] z-[4] animate-kqm-float-slow">
        <Image
          src="/assets/hero/dna-helix.png"
          alt=""
          width={1024}
          height={512}
          priority
          className="h-auto w-full object-contain opacity-90 drop-shadow-[0_0_24px_rgba(56,189,248,0.5)]"
        />
      </div>

      {/* Far-right Molecular Virus (clean transparent cutout) */}
      <div className="hidden md:block absolute -right-10 lg:-right-8 xl:-right-4 top-[13%] w-[180px] lg:w-[225px] xl:w-[265px] z-[4] animate-kqm-float">
        <Image
          src="/assets/hero/virus.png"
          alt=""
          width={1024}
          height={819}
          priority
          className="h-auto w-full object-contain drop-shadow-[0_0_28px_rgba(168,85,247,0.48)]"
        />
      </div>
    </div>
  );
}
