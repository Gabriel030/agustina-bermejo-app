const HTTP_METHODS = ['get', 'post', 'put', 'patch', 'delete'];

function keepSchemasOf(content) {
  if (!content) return undefined;
  return Object.fromEntries(Object.entries(content).map(([mediaType, media]) => [mediaType, { schema: media.schema }]));
}

function internShared(registry, value) {
  const key = JSON.stringify(value);
  if (!registry.has(key)) registry.set(key, value);
  return registry.get(key);
}

function pruneOperation(operation, registry) {
  const pruned = {};
  if (operation.requestBody?.content) pruned.requestBody = { content: keepSchemasOf(operation.requestBody.content) };
  pruned.responses = Object.fromEntries(
    Object.entries(operation.responses ?? {}).map(([status, response]) => [
      status,
      internShared(registry, response.content ? { content: keepSchemasOf(response.content) } : {}),
    ]),
  );
  return pruned;
}

function reachableSchemas(schemas, root) {
  const reached = {};
  const visit = (node) => {
    if (!node || typeof node !== 'object') return;
    if (typeof node.$ref === 'string') {
      const name = node.$ref.split('/').pop();
      if (!reached[name] && schemas[name]) {
        reached[name] = schemas[name];
        visit(schemas[name]);
      }
    }
    Object.values(node).forEach(visit);
  };
  visit(root);
  return reached;
}

export function pruneContract(contract, fixturePaths) {
  const registry = new Map();
  const kept = Object.entries(contract.paths).filter(([template]) => !fixturePaths || fixturePaths.has(template));
  const paths = Object.fromEntries(
    kept.map(([template, pathItem]) => [
      template,
      Object.fromEntries(HTTP_METHODS.filter((method) => pathItem[method]).map((method) => [method, pruneOperation(pathItem[method], registry)])),
    ]),
  );
  const schemas = fixturePaths ? reachableSchemas(contract.components.schemas, paths) : contract.components.schemas;
  return { openapi: contract.openapi, paths, components: { schemas } };
}

export function serializePrunedContract(pruned) {
  const counts = new Map();
  const countShared = (node) => {
    if (!node || typeof node !== 'object') return;
    counts.set(node, (counts.get(node) ?? 0) + 1);
    if (counts.get(node) === 1) Object.values(node).forEach(countShared);
  };
  countShared(pruned.paths);
  const shared = [...counts].filter(([node, count]) => count > 1 && !Array.isArray(node)).map(([node]) => node);
  const indexOf = new Map(shared.map((node, index) => [node, index]));
  const toSource = (root) =>
    JSON.stringify(root, (key, value) => (value !== root && indexOf.has(value) ? `__SHARED_${indexOf.get(value)}__` : value)).replace(
      /"__SHARED_(\d+)__"/g,
      'shared[$1]',
    );
  const body = toSource(pruned);
  const definitions = shared.map(toSource);
  return `const shared = []\n${definitions.map((definition, index) => `shared[${index}] = ${definition}`).join('\n')}\nconst contract = ${body}\nexport function loadContract() {\n  return contract\n}\n`;
}
