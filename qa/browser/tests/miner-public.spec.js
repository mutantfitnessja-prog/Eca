const { test, expect } = require('@playwright/test');

test.describe('HÉCATE MINER — public, read-only smoke tests', () => {
  test('home page is reachable and presents the virtual-mining product clearly', async ({ page }) => {
    const response = await page.goto('/');
    expect(response, 'navigation should return an HTTP response').not.toBeNull();
    expect(response.status()).toBe(200);
    await expect(page).toHaveTitle(/HÉCATE MINER/i);
    await expect(page.getByRole('heading', { level: 1 })).toContainText(/Controla tu producción/i);
    await expect(page.locator('a[href="#store"]:visible').first()).toBeVisible();
    await expect(page.locator('a[href="#affiliates"]:visible').first()).toBeVisible();
  });

  test('public catalog is readable and live sales remain disabled', async ({ request }) => {
    const response = await request.get('/api/products');
    expect(response.status()).toBe(200);
    const payload = await response.json();

    expect(payload).toHaveProperty('products');
    expect(Array.isArray(payload.products)).toBe(true);
    expect(payload.products.length).toBeGreaterThan(0);
    expect(payload.sales_enabled).toBe(false);

    for (const product of payload.products) {
      expect(product).toEqual(expect.objectContaining({
        id: expect.any(String),
        name: expect.any(String),
        price_cents: expect.any(Number),
        currency: 'eur'
      }));
    }
  });
});
