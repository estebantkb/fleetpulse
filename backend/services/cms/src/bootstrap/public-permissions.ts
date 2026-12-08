import type { Core } from '@strapi/strapi';

/**
 * Read-only actions the landing page needs (FTW-58). The landing is public, so its content
 * is public too: the Public role may only read published entries, never write.
 */
export const PUBLIC_READ_ACTIONS = [
  'api::hero.hero.find',
  'api::problem-solution.problem-solution.find',
  'api::problem-solution.problem-solution.findOne',
  'api::plan.plan.find',
  'api::plan.plan.findOne',
  'api::faq.faq.find',
  'api::faq.faq.findOne',
  'api::blog-post.blog-post.find',
  'api::blog-post.blog-post.findOne',
] as const;

/** Grants the missing read actions to the Public role. Safe to run on every start. */
export async function grantPublicRead(strapi: Core.Strapi): Promise<string[]> {
  const publicRole = await strapi.db
    .query('plugin::users-permissions.role')
    .findOne({ where: { type: 'public' } });
  if (!publicRole) {
    strapi.log.warn('[FTW-58] Public role not found: landing content stays private');
    return [];
  }

  const existing = await strapi.db
    .query('plugin::users-permissions.permission')
    .findMany({ where: { role: publicRole.id, action: { $in: [...PUBLIC_READ_ACTIONS] } } });
  const granted = new Set(existing.map((p: { action: string }) => p.action));

  const added: string[] = [];
  for (const action of PUBLIC_READ_ACTIONS) {
    if (granted.has(action)) continue;
    await strapi.db
      .query('plugin::users-permissions.permission')
      .create({ data: { action, role: publicRole.id } });
    added.push(action);
  }
  if (added.length > 0) {
    strapi.log.info(`[FTW-58] Public read granted: ${added.join(', ')}`);
  }
  return added;
}
