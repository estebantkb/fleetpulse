import type { Core } from '@strapi/strapi';
import { grantPublicRead } from './bootstrap/public-permissions';
import { seed, seedModeFrom } from './bootstrap/seed';

export default {
  register(/* { strapi }: { strapi: Core.Strapi } */) {},

  /**
   * FTW-58: the landing content types are readable by the Public role, and an empty CMS can
   * get starter content (CMS_SEED). Each environment (local, QA, PROD) runs its own CMS with
   * its own database, so these steps run once per environment.
   */
  async bootstrap({ strapi }: { strapi: Core.Strapi }) {
    await grantPublicRead(strapi);
    await seed(strapi, seedModeFrom(process.env.CMS_SEED));
  },
};
