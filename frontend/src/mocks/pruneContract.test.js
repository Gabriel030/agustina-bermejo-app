import { describe, expect, it } from 'vitest';
import { pruneContract, serializePrunedContract } from '@/mocks/pruneContract';

const CONTRACT = {
  openapi: '3.1.0',
  info: { title: 'ignored' },
  paths: {
    '/things/{id}': {
      parameters: [{ name: 'id' }],
      get: {
        summary: 'Gets a thing',
        parameters: [{ name: 'id' }],
        responses: {
          200: { description: 'ok', content: { 'application/json': { schema: { $ref: '#/components/schemas/Thing' }, example: { id: 1 } } } },
          404: { description: 'missing' },
        },
      },
      put: {
        description: 'Replaces a thing',
        requestBody: { required: true, content: { 'application/json': { schema: { $ref: '#/components/schemas/Thing' } } } },
        responses: { 204: { description: 'done' } },
      },
    },
  },
  components: { schemas: { Thing: { type: 'object', properties: { description: { type: 'string' } } } }, securitySchemes: { bearer: {} } },
};

describe('pruneContract', () => {
  it('keeps only the fixture paths and the schemas they reach', () => {
    const ok = (name) => ({ get: { responses: { 200: { content: { 'application/json': { schema: { $ref: `#/components/schemas/${name}` } } } } } } });
    const contract = {
      openapi: '3.1.0',
      paths: { '/used': ok('Page'), '/unused': ok('Other') },
      components: { schemas: { Page: { type: 'array', items: { $ref: '#/components/schemas/Item' } }, Item: { type: 'string' }, Other: { type: 'string' } } },
    };

    const pruned = pruneContract(contract, new Set(['/used']));

    expect(Object.keys(pruned.paths)).toEqual(['/used']);
    expect(Object.keys(pruned.components.schemas)).toEqual(['Page', 'Item']);
  });

  it('keeps the request and response schemas that the browser mocks read', () => {
    const pruned = pruneContract(CONTRACT);
    const item = pruned.paths['/things/{id}'];
    expect(item.get.responses[200].content['application/json']).toEqual({ schema: { $ref: '#/components/schemas/Thing' } });
    expect(item.put.requestBody.content['application/json'].schema).toEqual({ $ref: '#/components/schemas/Thing' });
    expect(pruned.components.schemas.Thing.properties.description).toEqual({ type: 'string' });
  });

  it('keeps declared statuses without content so undeclared statuses stay detectable', () => {
    const pruned = pruneContract(CONTRACT);
    expect(pruned.paths['/things/{id}'].get.responses[404]).toEqual({});
    expect(pruned.paths['/things/{id}'].get.responses[500]).toBeUndefined();
  });

  it('drops documentation, parameters and security schemes', () => {
    const pruned = pruneContract(CONTRACT);
    expect(JSON.stringify(pruned)).not.toMatch(/Gets a thing|Replaces a thing|example|securitySchemes|"parameters"/);
  });

  it('serializes to a module whose contract equals the pruned one while sharing identical responses', () => {
    const twin = { ...CONTRACT, paths: { ...CONTRACT.paths, '/other': { get: CONTRACT.paths['/things/{id}'].get } } };
    const pruned = pruneContract(twin);
    const source = serializePrunedContract(pruned).replace('export function', 'function');
    const load = new Function(`${source}\nreturn loadContract()`);
    expect(load()).toEqual(JSON.parse(JSON.stringify(pruned)));
    expect(source.match(/shared\[0\] =/g)).toHaveLength(1);
    expect(source.length).toBeLessThan(JSON.stringify(pruned).length + 200);
  });
});
