/** @jest-environment node */
const fs = require('fs');
const os = require('os');
const path = require('path');
const webpack = require('webpack');
const MiniCssExtractPlugin = require('mini-css-extract-plugin');
const AwePagePlugin = require('../../../src/plugins/awe-page-plugin');

const TEMPLATE = '<html th:with="a=#{b}"><head><title>$&</title></head>\n<body><div id="root"></div></body></html>';

// The plugin runs in a real webpack: what it relies on (the files of the entry points, the names once webpack has the
// content hashes, the watched files) belongs to webpack
describe('awe-react-client/plugins/awe-page-plugin', () => {
  let folder;
  let watching;
  const file = name => path.join(folder, name);
  const page = (name = 'templates/index.html') => fs.readFileSync(file(name), 'utf8');

  beforeEach(() => {
    folder = fs.realpathSync(fs.mkdtempSync(path.join(os.tmpdir(), 'awe-page-')));
    fs.writeFileSync(file('template.html'), TEMPLATE);
    fs.writeFileSync(file('vendor.css'), '.vendor {color: red}');
    fs.writeFileSync(file('vendor.js'), 'import "./vendor.css"; globalThis.vendor = 1;');
    fs.writeFileSync(file('lazy.js'), 'export default 2;');
    fs.writeFileSync(file('main.css'), '.main {color: red}');
    fs.writeFileSync(file('main.js'), 'import "./vendor"; import "./main.css"; import("./lazy").then(console.log);');
  });

  afterEach(async () => {
    if (watching) {
      await new Promise(resolve => { watching.close(resolve); });
      watching = null;
    }
    fs.rmSync(folder, {recursive: true, force: true});
  });

  const compiler = ({options = {template: file('template.html')}, name = '[name]', query = '', plugins = []} = {}) => webpack({
    mode: 'production',
    context: folder,
    entry: {bundle: './main.js'},
    output: {path: file('static'), filename: `js/${name}.js${query}`},
    module: {rules: [{test: /\.css$/, use: [MiniCssExtractPlugin.loader, require.resolve('css-loader')]}]},
    optimization: {
      minimize: false,
      splitChunks: {cacheGroups: {commons: {test: /vendor/, name: 'commons', chunks: 'initial', enforce: true}}}
    },
    plugins: [new MiniCssExtractPlugin({filename: `css/${name}.css${query}`}), new AwePagePlugin(options), ...plugins]
  });

  const build = settings => new Promise((resolve, reject) => {
    const instance = compiler(settings);
    instance.run((error, stats) => instance.close(() => (error ? reject(error) : resolve(stats.toJson({errors: true})))));
  });

  /**
   * Watch the application
   * @param {object} settings Settings of the compiler
   * @returns {Function} Function that makes a change and waits for the rebuild that meets the condition
   */
  const watch = async (settings) => {
    let check = () => {};
    const until = (change, condition) => new Promise((resolve, reject) => {
      check = (error, stats) => {
        if (error) reject(error);
        else if (condition(stats)) resolve(stats);
      };
      change();
    });
    await until(() => {
      watching = compiler(settings).watch({aggregateTimeout: 20}, (error, stats) => check(error, stats));
    }, () => true);
    return until;
  };

  it('links the styles and scripts of the entry points from the context root, without the on demand chunks', async () => {
    const {errors} = await build();

    expect(errors).toEqual([]);
    expect(page()).toBe('<html th:with="a=#{b}"><head><title>$&</title>'
      + '<link rel="stylesheet" th:href="@{/css/commons.css}"/><link rel="stylesheet" th:href="@{/css/bundle.css}"/></head>\n'
      + '<body><div id="root"></div>'
      + '<script defer="defer" th:src="@{/js/commons.js}"></script><script defer="defer" th:src="@{/js/bundle.js}"></script>'
      + '</body></html>');
  });

  it.each([
    ['in the name', {name: '[name].[contenthash]'}],
    ['in the query', {query: '?[contenthash]'}]
  ])('links the files by their final name when it has the content hash %s', async (_place, settings) => {
    await build(settings);

    const links = [...page().matchAll(/@\{\/([^}]+)\}/g)].map(match => match[1]);
    expect(links).toHaveLength(4);
    expect(links.filter(link => !fs.existsSync(file(`static/${link.split('?')[0]}`)))).toEqual([]);
  });

  it('uses the page template of the client by default and writes the page to the given file', async () => {
    await build({options: {filename: '../pages/home.html'}});

    expect(page('pages/home.html')).toContain('<div id="splash"');
    expect(page('pages/home.html')).toContain('th:src="@{/js/bundle.js}"');
  });

  it('reports a template without a place for the links instead of writing a page that loads nothing', async () => {
    fs.writeFileSync(file('template.html'), '<div id="root"></div>');

    const {errors} = await build();

    expect(errors.map(error => error.message).join()).toContain('</head>');
    expect(fs.existsSync(file('templates/index.html'))).toBe(false);
  });

  it('rebuilds the page when the template changes, also after the template was missing', async () => {
    const until = await watch();

    await until(() => fs.writeFileSync(file('template.html'), TEMPLATE.replace('root', 'changed')), stats => !stats.hasErrors());
    expect(page()).toContain('id="changed"');
    // A client that is built or installed again removes its template for a moment: the watch has to survive it
    await until(() => fs.rmSync(file('template.html')), stats => stats.hasErrors());
    await until(() => fs.writeFileSync(file('template.html'), TEMPLATE.replace('root', 'restored')), stats => !stats.hasErrors());
    expect(page()).toContain('id="restored"');
  });

  it('leaves the page as it is when only the code changes, also with hot module replacement', async () => {
    const until = await watch({plugins: [new webpack.HotModuleReplacementPlugin()]});
    const before = page();
    const written = fs.statSync(file('templates/index.html')).mtimeMs;

    const stats = await until(() => fs.writeFileSync(file('vendor.js'), 'import "./vendor.css"; globalThis.vendor = 3;'),
      current => current.toJson({assets: true}).assets.some(asset => asset.name.includes('hot-update')));

    expect(stats.hasErrors()).toBe(false);
    expect(page()).toBe(before);
    expect(fs.statSync(file('templates/index.html')).mtimeMs).toBe(written);
  });
});
