const path = require('path');

const NAME = 'AwePagePlugin';

/**
 * Writes the page of the application: the template of the client with the styles and scripts of the entry points, as
 * Thymeleaf links from the context root (Spring only adds the content hash of the resource chain to those links)
 */
class AwePagePlugin {
  /**
   * @param {object} [options] Options
   * @param {string} [options.template] Absolute path of the page template
   * @param {string} [options.filename] Page to write, relative to the output path of webpack
   */
  constructor({template = path.resolve(__dirname, '../template.html'), filename = '../templates/index.html'} = {}) {
    this.template = template;
    this.filename = filename;
  }

  apply(compiler) {
    const {Compilation, WebpackError, sources} = compiler.webpack;
    let page = new sources.RawSource('');

    compiler.hooks.thisCompilation.tap(NAME, (compilation) => {
      // Once webpack has put the final content hashes in the names of the files
      const stage = Compilation.PROCESS_ASSETS_STAGE_OPTIMIZE_HASH + 1;
      compilation.hooks.processAssets.tapPromise({name: NAME, stage}, async () => {
        compilation.fileDependencies.add(this.template);
        try {
          const template = await this.readTemplate(compilation);
          const html = AwePagePlugin.link(template, compilation);
          // In watch mode webpack writes a new source again even with the same content: keep the source of the same page
          page = page.source() === html ? page : new sources.RawSource(html);
          compilation.emitAsset(this.filename, page);
        } catch (error) {
          // A rejected hook stops webpack, also in watch mode: an error of the compilation lets the watch go on
          compilation.errors.push(new WebpackError(`${NAME}: ${this.template}: ${error.message}`));
        }
      });
    });
  }

  readTemplate({inputFileSystem}) {
    return new Promise((resolve, reject) => {
      inputFileSystem.readFile(this.template, (error, content) => (error ? reject(error) : resolve(content.toString())));
    });
  }

  static link(template, compilation) {
    const files = [...new Set([...compilation.entrypoints.values()].flatMap(entrypoint => entrypoint.getFiles()))]
      // The updates of the hot module replacement are files of the entry points too, but only the running page asks for them
      .filter(file => !compilation.getAsset(file)?.info.hotModuleReplacement);
    const links = (extension, toLink) => files.filter(file => file.split('?')[0].endsWith(extension)).map(file => toLink(file)).join('');

    return [
      ['</head>', links('.css', file => `<link rel="stylesheet" th:href="@{/${file}}"/>`)],
      ['</body>', links('.js', file => `<script defer="defer" th:src="@{/${file}}"></script>`)]
    ].reduce((html, [tag, tags]) => {
      if (!html.includes(tag)) {
        throw new Error(`the template has no ${tag}`);
      }
      return html.replace(tag, () => tags + tag);
    }, template);
  }
}

module.exports = AwePagePlugin;
