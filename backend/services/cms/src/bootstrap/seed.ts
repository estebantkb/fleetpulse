import type { Core } from '@strapi/strapi';

/**
 * Starter content for an empty CMS (FTW-58), so the landing of FTW-45 has every block to
 * render. Controlled by CMS_SEED:
 *   off        (default) nothing is created
 *   draft      entries are created as drafts: the Product Owner reviews and publishes them
 *   published  entries are published at once (local development only)
 * Only content types that are still empty are seeded, so editors' changes are never touched.
 * Texts and prices are placeholders to be replaced by the Product Owner.
 */
export type SeedMode = 'off' | 'draft' | 'published';

export function seedModeFrom(value: string | undefined): SeedMode {
  const mode = (value ?? 'off').trim().toLowerCase();
  if (mode === 'draft' || mode === 'published') return mode;
  return 'off';
}

const cta = (label: string, url: string) => ({ label, url });

export const SEED = {
  hero: {
    title: 'Your fleet, live on one map',
    subtitle:
      'FleetPulse tracks every vehicle in real time, stores the route history and lets you act from the web, the desktop or your Android phone.',
    signIn: cta('Sign in', '/app/'),
    downloadApp: cta('Download the Android app', '/downloads/fleetpulse.apk'),
  },
  problemSolutions: [
    {
      order: 1,
      problemTitle: 'You do not know where your vehicles are',
      problemText: 'Calls and messages are the only way to find a driver.',
      solutionTitle: 'Live map',
      solutionText: 'Every vehicle sends its position and the map updates in real time.',
      icon: 'map',
    },
    {
      order: 2,
      problemTitle: 'Routes leave no trace',
      problemText: 'Without history there is no way to check delays or detours.',
      solutionTitle: 'Route history',
      solutionText: 'Positions are stored, so any trip can be replayed later.',
      icon: 'history',
    },
    {
      order: 3,
      problemTitle: 'Customers keep asking when their order arrives',
      problemText: 'The team loses time answering the same question.',
      solutionTitle: 'Public tracking link',
      solutionText: 'Customers follow the delivery themselves with a link.',
      icon: 'link',
    },
  ],
  plans: [
    {
      code: 'PERSONAL',
      name: 'Personal',
      order: 1,
      description: 'For one owner and a few vehicles.',
      monthlyPrice: 0,
      currency: 'USD',
      historyRetentionDays: 7,
      highlighted: false,
      features: [{ text: 'Live map', included: true }, { text: '7 days of route history', included: true }],
      callToAction: cta('Start', '/app/'),
    },
    {
      code: 'FLEET',
      name: 'Fleet',
      order: 2,
      description: 'For small fleets with drivers.',
      monthlyPrice: 0,
      currency: 'USD',
      historyRetentionDays: 30,
      highlighted: true,
      features: [
        { text: 'Live map', included: true },
        { text: '30 days of route history', included: true },
        { text: 'Public tracking link', included: true },
      ],
      callToAction: cta('Start', '/app/'),
    },
    {
      code: 'BUSINESS',
      name: 'Business',
      order: 3,
      description: 'For companies with several operators.',
      monthlyPrice: 0,
      currency: 'USD',
      historyRetentionDays: 90,
      highlighted: false,
      features: [
        { text: 'Live map', included: true },
        { text: '90 days of route history', included: true },
        { text: 'Public tracking link', included: true },
        { text: 'Assistant', included: true },
      ],
      callToAction: cta('Contact us', 'mailto:sales@example.com'),
    },
  ],
  faqs: [
    {
      order: 1,
      question: 'Which devices can send positions?',
      answer: 'The FleetPulse Android app and GPS trackers that speak the supported protocols.',
      category: 'devices',
    },
    {
      order: 2,
      question: 'How long is the route history kept?',
      answer: 'It depends on the plan: 7, 30 or 90 days.',
      category: 'plans',
    },
  ],
  blogPosts: [
    {
      title: 'Welcome to FleetPulse',
      slug: 'welcome-to-fleetpulse',
      excerpt: 'Why we built a live fleet map for small and medium fleets.',
      author: 'FleetPulse team',
      body: [
        {
          type: 'paragraph',
          children: [{ type: 'text', text: 'Placeholder article. Replace it from the CMS.' }],
        },
      ],
    },
  ],
};

type Uid =
  | 'api::hero.hero'
  | 'api::problem-solution.problem-solution'
  | 'api::plan.plan'
  | 'api::faq.faq'
  | 'api::blog-post.blog-post';

async function isEmpty(strapi: Core.Strapi, uid: Uid): Promise<boolean> {
  // Drafts count too: a type the editors already started is never seeded again.
  return (await strapi.documents(uid).count({ status: 'draft' })) === 0;
}

async function createAll(strapi: Core.Strapi, uid: Uid, items: object[], mode: SeedMode) {
  for (const data of items) {
    // The Document Service accepts the plain JSON of the schema.
    await strapi.documents(uid).create({ data: data as never, status: mode === 'published' ? 'published' : undefined });
  }
}

/** Seeds the empty content types. Returns the UIDs that were seeded. */
export async function seed(strapi: Core.Strapi, mode: SeedMode): Promise<Uid[]> {
  if (mode === 'off') return [];
  const plan: Array<[Uid, object[]]> = [
    ['api::hero.hero', [SEED.hero]],
    ['api::problem-solution.problem-solution', SEED.problemSolutions],
    ['api::plan.plan', SEED.plans],
    ['api::faq.faq', SEED.faqs],
    ['api::blog-post.blog-post', SEED.blogPosts],
  ];
  const seeded: Uid[] = [];
  for (const [uid, items] of plan) {
    if (!(await isEmpty(strapi, uid))) continue;
    await createAll(strapi, uid, items, mode);
    seeded.push(uid);
  }
  if (seeded.length > 0) {
    strapi.log.info(`[FTW-58] Seeded (${mode}): ${seeded.join(', ')}`);
  }
  return seeded;
}
