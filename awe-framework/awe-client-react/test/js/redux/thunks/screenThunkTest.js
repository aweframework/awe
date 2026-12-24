import download from 'downloadjs';
import * as screenThunks from '../../../../src/redux/thunks/screen';
import * as componentThunks from '../../../../src/redux/thunks/components';
import ComponentRegistry from '../../../../src/redux/registry/ComponentRegistry';
import { ADD_ACTIONS_TOP } from '../../../../src/redux/actions/actions';
import { navigationActions } from '../../../../src/redux/actions/navigation';
import ViewRegistry from '../../../../src/redux/registry/ViewRegistry';
import MenuRegistry from '../../../../src/redux/registry/MenuRegistry';
import { clearClassChanges, rememberClassChange } from '../../../../src/utilities/classChanges';

// downloadjs removes its anchor from the body in a timer (66 ms) that outlives the test: when the next test
// cleans the body first, that removal throws NotFoundError in jsdom. The thunk only needs to know that the
// download was requested, so the library is replaced by a mock
jest.mock('downloadjs', () => jest.fn());

describe('awe-react-client/test/js/redux/thunks/screenThunkTest.js', () => {
  let dispatch;
  let getState;

  beforeEach(() => {
    dispatch = jest.fn();
    getState = jest.fn().mockReturnValue({
      settings: {},
      components: {}
    });
    global.fetch = jest.fn();
    window.fetch = global.fetch;
    // Clean body between tests
    document.body.innerHTML = '';
  });

  describe('logoutAction', () => {
    it('debería limpiar el stack, desconectar el websocket y enviar un formulario de logout', () => {
      // Espiamos el submit para no navegar y poder comprobar que se invoca
      const submitSpy = jest.spyOn(HTMLFormElement.prototype, 'submit').mockImplementation(() => {});

      // Act
      screenThunks.logoutAction()(dispatch, getState);

      // Assert dispatches
      expect(dispatch).toHaveBeenCalled();
      const calls = dispatch.mock.calls.map(a => a[0]);
      // 1) DELETE_STACK
      expect(calls[0].type).toBe('DELETE_STACK');
      // 2) ADD_ACTIONS_TOP con disconnectWebsocket
      expect(calls[1].type).toBe(ADD_ACTIONS_TOP);
      expect(Array.isArray(calls[1].payload)).toBe(true);
      expect(calls[1].payload[0]).toEqual({ type: 'disconnectWebsocket' });

      // Assert formulario creado y enviado
      expect(submitSpy).toHaveBeenCalled();
      const form = document.body.querySelector('form');
      expect(form).not.toBeNull();
      expect(form.method.toLowerCase()).toBe('post');
      expect(typeof form.action).toBe('string');
      expect(form.action).toContain('/action/logout');
    });
  });

  describe('redirectAction', () => {
    it('debería abrir en nueva ventana cuando newWindow=true y aceptar la acción', () => {
      const openSpy = jest.spyOn(window, 'open').mockImplementation(() => null);
      const action = { target: 'https://example.com', parameters: { newWindow: true } };

      screenThunks.redirectAction(action)(dispatch, getState);

      expect(openSpy).toHaveBeenCalledWith('https://example.com', '_blank');
      const last = dispatch.mock.calls.at(-1)[0];
      expect(last.type).toBe('ACCEPT_ACTION');
    });

    it('debería redirigir en la misma ventana por defecto y aceptar la acción', () => {
      const openSpy = jest.spyOn(window, 'open').mockImplementation(() => null);
      const action = { target: 'https://example.com' };

      screenThunks.redirectAction(action)(dispatch, getState);

      expect(openSpy).toHaveBeenCalledWith('https://example.com', '_self');
      const last = dispatch.mock.calls.at(-1)[0];
      expect(last.type).toBe('ACCEPT_ACTION');
    });
  });

  describe('changeLanguageAction', () => {
    it('debería actualizar el idioma desde parámetros y aceptar', () => {
      const action = { parameters: { language: 'es' } };
      screenThunks.changeLanguageAction(action)(dispatch, getState);
      const types = dispatch.mock.calls.map(a => a[0].type);
      expect(types[0]).toBe('UPDATE_SETTINGS');
      expect(types[1]).toBe('ACCEPT_ACTION');
    });

    it('debería tomar el idioma del componente target si no viene en parámetros', () => {
      const state = {
        settings: {},
        components: {
          langComp: { model: { values: [{ value: 'fr', selected: true }] } }
        }
      };
      getState.mockReturnValue(state);
      const action = { parameters: { target: 'langComp' } };
      screenThunks.changeLanguageAction(action)(dispatch, getState);
      const [update] = dispatch.mock.calls.map(a => a[0]).filter(a => a.type === 'UPDATE_SETTINGS');
      expect(update.payload.language).toBe('fr');
    });
  });

  describe('changeThemeAction', () => {
    it('debería actualizar el tema desde parámetros y aceptar', () => {
      const action = { parameters: { theme: 'dark' } };
      screenThunks.changeThemeAction(action)(dispatch, getState);
      const types = dispatch.mock.calls.map(a => a[0].type);
      expect(types[0]).toBe('UPDATE_SETTINGS');
      expect(types[1]).toBe('ACCEPT_ACTION');
    });

    it('debería tomar el tema del componente target si no viene en parámetros', () => {
      const state = {
        settings: {},
        components: {
          themeComp: { model: { values: [{ value: 'light', selected: true }] } }
        }
      };
      getState.mockReturnValue(state);
      const action = { parameters: { target: 'themeComp' } };
      screenThunks.changeThemeAction(action)(dispatch, getState);
      const [update] = dispatch.mock.calls.map(a => a[0]).filter(a => a.type === 'UPDATE_SETTINGS');
      expect(update.payload.theme).toBe('light');
    });

    it('reads the theme appearance again from the server after the theme change', () => {
      screenThunks.changeThemeAction({ parameters: { theme: 'sky' } })(dispatch, getState);

      const calls = dispatch.mock.calls.map(a => a[0]);
      expect(calls).toHaveLength(3);
      expect(typeof calls[2]).toBe('function');
    });

    it('forgets the colour mode and the language chosen on the sign-in page once the login completed, as the server saved them', () => {
      sessionStorage.setItem('awe-login-mode-pending', 'dark');
      sessionStorage.setItem('awe-login-language-pending', 'es-ES');

      screenThunks.changeThemeAction({ parameters: { theme: 'sky' } })(dispatch, getState);

      expect(sessionStorage.getItem('awe-login-mode-pending')).toBeNull();
      expect(sessionStorage.getItem('awe-login-language-pending')).toBeNull();
    });

    it('does not read the theme appearance when there is no theme', () => {
      screenThunks.changeThemeAction({ parameters: {} })(dispatch, getState);

      expect(dispatch.mock.calls.map(a => a[0].type)).toEqual(['ACCEPT_ACTION']);
    });
  });

  describe('refreshThemeAppearanceAction', () => {
    const response = (body) => ({ ok: true, json: () => Promise.resolve(body) });

    it('reads the appearance endpoint and stores only its appearance fields', async () => {
      getState.mockReturnValue({ settings: { token: 'token-1' }, components: {} });
      global.fetch.mockResolvedValue(response({
        theme: 'sky', cometUID: 'other', reloadCurrentScreen: true, initialURL: '/x',
        themePrimary: '#4f46e5', themeSurface: 'auto', themeMode: 'dark', density: 'compact',
        themePalette: { '--awe-primary-500': '#4f46e5' }
      }));

      await screenThunks.refreshThemeAppearanceAction()(dispatch, getState);

      expect(global.fetch).toHaveBeenCalledWith(expect.stringMatching(/\/settings\/appearance$/),
        expect.objectContaining({ method: 'POST', headers: expect.objectContaining({ Authorization: 'token-1' }) }));
      expect(dispatch.mock.calls.map(a => a[0])).toEqual([{
        type: 'UPDATE_SETTINGS',
        payload: {
          themePrimary: '#4f46e5', themeSurface: 'auto', themeMode: 'dark', density: 'compact',
          themePalette: { '--awe-primary-500': '#4f46e5' }
        }
      }]);
    });

    it('keeps only the response of the last request', async () => {
      let resolveFirst;
      global.fetch
        .mockReturnValueOnce(new Promise(resolve => { resolveFirst = resolve; }))
        .mockResolvedValueOnce(response({ themeMode: 'dark' }));

      const first = screenThunks.refreshThemeAppearanceAction()(dispatch, getState);
      await screenThunks.refreshThemeAppearanceAction()(dispatch, getState);
      resolveFirst(response({ themeMode: 'light' }));
      await first;

      expect(dispatch.mock.calls.map(a => a[0].payload)).toEqual([{ themeMode: 'dark' }]);
    });

    it('logs a failed request and does not change the settings', async () => {
      const consoleError = jest.spyOn(console, 'error').mockImplementation(() => {});
      const error = new Error('offline');
      global.fetch.mockRejectedValue(error);

      await screenThunks.refreshThemeAppearanceAction()(dispatch, getState);

      expect(dispatch).not.toHaveBeenCalled();
      expect(consoleError).toHaveBeenCalledWith('Error reading the theme appearance:', error);
      consoleError.mockRestore();
    });
  });

  describe('reloadScreenAction', () => {
    it('debería navegar con replace:true y aceptar', () => {
      jest.spyOn(navigationActions, 'navigateTo').mockImplementation((target, options) => ({ type: 'NAVIGATE_TO', payload: { target, options } }));
      const action = { type: 'screen', target: '/home' };
      screenThunks.reloadScreenAction(action, '/home')(dispatch, getState);

      const [nav, accept] = dispatch.mock.calls.map(a => a[0]);
      expect(nav.type).toBe('NAVIGATE_TO');
      expect(nav.payload.options.replace).toBe(true);
      expect(accept.type).toBe('ACCEPT_ACTION');
    });
  });

  describe('backAction', () => {
    it('debería navegar hacia atrás y aceptar', () => {
      jest.spyOn(navigationActions, 'navigateTo').mockImplementation((target, options) => ({ type: 'NAVIGATE_TO', payload: { target, options } }));
      const action = { type: 'back' };
      screenThunks.backAction(action)(dispatch, getState);

      const [nav, accept] = dispatch.mock.calls.map(a => a[0]);
      expect(nav.type).toBe('NAVIGATE_TO');
      expect(nav.payload.target).toBe(-1);
      expect(accept.type).toBe('ACCEPT_ACTION');
    });
  });

  describe('screenAction', () => {
    beforeEach(() => {
      jest.spyOn(navigationActions, 'navigateTo').mockImplementation((target, options) => ({ type: 'NAVIGATE_TO', payload: { target, options } }));
    });

    it('navega a ruta absoluta y acepta', () => {
      const action = { parameters: { screen: '/absoluta' }, target: '/absoluta' };
      screenThunks.screenAction(action, '/otro')(dispatch, () => ({ settings: {} }));
      const [nav, accept] = dispatch.mock.calls.map(a => a[0]);
      expect(nav.type).toBe('NAVIGATE_TO');
      expect(nav.payload.target).toBe('/absoluta');
      expect(accept.type).toBe('ACCEPT_ACTION');
    });

    it('navigates to a fresh screen when the action comes from a menu option (#934)', () => {
      const action = { origin: 'menu', parameters: { screen: '/absoluta' }, target: '/absoluta' };
      screenThunks.screenAction(action, '/otro')(dispatch, () => ({ settings: {} }));
      const [nav] = dispatch.mock.calls.map(a => a[0]);
      expect(nav.payload.options.state).toEqual({ freshScreen: true });
    });

    it('does not ask for a fresh screen when the action has no origin (#934)', () => {
      const action = { parameters: { screen: '/absoluta' }, target: '/absoluta' };
      screenThunks.screenAction(action, '/otro')(dispatch, () => ({ settings: {} }));
      const [nav] = dispatch.mock.calls.map(a => a[0]);
      expect(nav.payload.options.state).toBeUndefined();
    });

    describe('origin of the screen opened (#938)', () => {
      const open = (action, pathname = '/users') =>
        screenThunks.screenAction({parameters: {screen: '/detail'}, target: '/detail', ...action}, pathname)(dispatch, () => ({settings: {}}));

      beforeEach(() => {
        ViewRegistry.setView('report', {option: 'users', title: 'Users'});
        MenuRegistry.setBreadcrumbs('users', [{label: 'Settings', name: 'settings', group: true}, {label: 'Users', name: 'users'}]);
      });

      afterEach(() => {
        MenuRegistry.clear();
        ViewRegistry.setView('report', {loading: true});
      });

      it('keeps the levels of the screen it leaves, which goes back to it, when the screen is not opened from the menu', () => {
        open({});

        expect(MenuRegistry.getOrigin()).toEqual([{label: 'Settings', name: 'settings', group: true}, {label: 'Users', path: '/users', option: 'users'}]);
      });

      it('keeps the option of the screen it leaves, to know whether the next screen is on its menu path', () => {
        open({});

        expect(MenuRegistry.getOrigin().pop()).toMatchObject({path: '/users', option: 'users'});
      });

      it('adds the screen it leaves to the origin of the screens before it', () => {
        MenuRegistry.setOrigin([{label: 'Home page', path: '/home'}]);
        ViewRegistry.setView('report', {option: 'detail', title: 'Detail'});
        MenuRegistry.setBreadcrumbs('users', []);

        open({parameters: {screen: '/next'}, target: '/next'}, '/detail');

        expect(MenuRegistry.getOrigin()).toEqual([{label: 'Home page', path: '/home'}, {label: 'Detail', path: '/detail', option: 'detail'}]);
      });

      it('forgets the origin when the screen is launched from the menu', () => {
        MenuRegistry.setOrigin([{label: 'Home page', path: '/home'}]);

        open({origin: 'menu'});

        expect(MenuRegistry.getOrigin()).toEqual([]);
      });

      it('keeps the origin when the screen is reloaded and does not leave', () => {
        MenuRegistry.setOrigin([{label: 'Home page', path: '/home'}]);

        open({reload: true, parameters: {screen: '/users'}, target: '/users'});

        expect(MenuRegistry.getOrigin()).toEqual([{label: 'Home page', path: '/home'}]);
      });
    });

    it('navega a ruta relativa usando context', () => {
      const action = { context: 'orders', parameters: { screen: 'list' }, target: 'list' };
      screenThunks.screenAction(action, '/app/home')(dispatch, () => ({ settings: {} }));
      const [nav] = dispatch.mock.calls.map(a => a[0]);
      expect(nav.payload.target).toBe('/orders/list');
      expect(nav.payload.options.relative).toBe('path');
    });

    it('navega a ruta relativa usando parent del pathname cuando no hay context', () => {
      const action = { parameters: { screen: 'd' }, target: 'd' };
      screenThunks.screenAction(action, '/a/b/c')(dispatch, () => ({ settings: {} }));
      const [nav] = dispatch.mock.calls.map(a => a[0]);
      expect(nav.payload.target).toBe('/a/b/d');
    });

    it('guia a la pantalla publica de cambio de contraseña caducada y despues vuelve al login', () => {
      // Respuesta del login con la contraseña caducada: no hay token porque no hay sesion
      const change = { context: 'screen', parameters: { screen: 'change-expired-password' } };
      screenThunks.screenAction(change, '/')(dispatch, () => ({ settings: {} }));
      const [nav, accept] = dispatch.mock.calls.map(a => a[0]);
      expect(nav.type).toBe('NAVIGATE_TO');
      expect(nav.payload.target).toBe('/screen/change-expired-password');
      expect(accept.type).toBe('ACCEPT_ACTION');

      // Tras el cambio el servidor devuelve al usuario al login
      dispatch.mockClear();
      const signin = { parameters: { connectionToken: 'abc' }, target: '/' };
      screenThunks.screenAction(signin, '/screen/change-expired-password')(dispatch, () => ({ settings: {} }));
      expect(dispatch.mock.calls[0][0].payload.target).toBe('/');
    });

    it('actualiza token si viene en parámetros', () => {
      const action = { parameters: { token: 'TKN', screen: '/home' }, target: '/home' };
      screenThunks.screenAction(action, '/old')(dispatch, () => ({ settings: {} }));
      const types = dispatch.mock.calls.map(a => a[0].type);
      expect(types[0]).toBe('UPDATE_SETTINGS');
    });

    it('reloads the current screen when the reload comes in the parameters, as ScreenActionBuilder sends it (#1059)', () => {
      const action = { parameters: { screen: '/same', reload: true }, target: '/same' };
      screenThunks.screenAction(action, '/same')(dispatch, () => ({ settings: {} }));
      const [nav, accept] = dispatch.mock.calls.map(a => a[0]);
      expect(nav.type).toBe('NAVIGATE_TO');
      expect(nav.payload.target).toBe('/same');
      expect(accept.type).toBe('ACCEPT_ACTION');
    });

    it('si target es igual al pathname y reloadCurrentScreen=true, hace reload', () => {
      const action = { parameters: { screen: '/same' }, target: '/same' };
      screenThunks.screenAction(action, '/same')(dispatch, () => ({ settings: { reloadCurrentScreen: true } }));

      // Debe despacharse una función (thunk) de reloadScreenAction como segundo dispatch
      const calls = dispatch.mock.calls;
      expect(typeof calls[0][0]).toBe('function');

      // Ejecutamos ese thunk y comprobamos que navega con replace:true
      const innerDispatch = jest.fn();
      calls[0][0](innerDispatch);
      const [nav, accept] = innerDispatch.mock.calls.map(a => a[0]);
      expect(nav.type).toBe('NAVIGATE_TO');
      expect(nav.payload.options.replace).toBe(true);
      expect(accept.type).toBe('ACCEPT_ACTION');
    });
  });

  describe('loadScreen', () => {
    it('gestiona error cuando no hay structure enviando mensaje', async () => {
      jest.spyOn(window, 'fetch').mockReturnValue(Promise.resolve({ status: 500, message: 'ERR' }));
      const t = (k) => k;
      await screenThunks.loadScreen('v', 'op', t)(dispatch, () => ({ settings: { token: 'TOK' } }));
      const addTop = dispatch.mock.calls.map(a => a[0]).find(a => a.type === ADD_ACTIONS_TOP);
      expect(addTop).toBeDefined();
    });

    it('gives the option of the loaded screen to the currentOption of the base view, which shows the favourite star (#1061)', async () => {
      const update = jest.spyOn(componentThunks, 'updateModelWithDependencies');
      jest.spyOn(window, 'fetch').mockResolvedValue({
        ok: true,
        json: async () => ({ structure: {}, messages: [], screen: { option: 'users' }, components: [] })
      });
      // The base of a component (its address) is in the registry; the store keeps only its changes
      ComponentRegistry.register('currentOption', { uid: 'currentOption', address: { view: 'base', component: 'currentOption' } });
      const state = { settings: { token: 'TOK' }, components: {} };

      await screenThunks.loadScreen('report', 'users', (k) => k)(dispatch, () => state);

      expect(update).toHaveBeenCalledWith({ view: 'base', component: 'currentOption' }, { values: [{ value: 'users', label: 'users', selected: true }] });
      update.mockRestore();
      ComponentRegistry.unregister('currentOption');
    });

    it.each([['base', 1], ['report', 0]])('gives the favourite state only to the button of the base view: a favourite of %s gets %i actions (#1075)', async (view, expected) => {
      const action = { type: 'update-controller', address: { view: 'base', component: 'favourite' }, parameters: { attribute: 'icon', value: 'star-o' } };
      const message = { type: 'message' };
      jest.spyOn(window, 'fetch').mockResolvedValue({
        ok: true,
        json: async () => ({ structure: {}, messages: [], screen: { option: 'users' }, components: [], actions: [action, message] })
      });
      // The load of the report clears its components: this one is added by the screen loaded
      const register = jest.spyOn(componentThunks, 'updateViewComponentsWithDependencies').mockImplementation(() => {
        ComponentRegistry.register('favourite', { uid: 'favourite', address: { view, component: 'favourite' } });
        return { type: 'TEST' };
      });

      await screenThunks.loadScreen('report', 'users', (k) => k)(dispatch, () => ({ settings: { token: 'TOK' }, components: {} }));

      const { payload } = dispatch.mock.calls.map(a => a[0]).find(a => a.type === ADD_ACTIONS_TOP);
      expect(payload).toEqual([...(expected ? [action] : []), message]);
      register.mockRestore();
      ComponentRegistry.unregister('favourite');
    });

    describe('refused screen data (#935)', () => {
      const answer = (status, text) => window.fetch.mockResolvedValue({ok: false, status, text: () => Promise.resolve(text)});

      it('answers a 401 on /screen-data with the session-expired client action, not with a message (#935, S6)', async () => {
        answer(401, JSON.stringify({message: 'ERROR_MESSAGE_SESSION_EXPIRED'}));

        await screenThunks.loadScreen('view-a', 'option-a', (key) => key)(dispatch, () => ({ settings: { token: 'TOK' }, components: {} }));

        const addTop = dispatch.mock.calls.map(a => a[0]).find(a => a.type === ADD_ACTIONS_TOP);
        expect(addTop.payload.map(a => a.type)).toEqual(['session-expired']);
      });

      it('answers a 404 on /screen-data with the not-found message, never with the raw body or a connection message (#935, S7)', async () => {
        answer(404, '<html><body>Page Not Found</body></html>');

        await screenThunks.loadScreen('view-a', 'option-a', (key) => key)(dispatch, () => ({ settings: { token: 'TOK' }, components: {} }));

        const addTop = dispatch.mock.calls.map(a => a[0]).find(a => a.type === ADD_ACTIONS_TOP);
        expect(addTop.payload.map(a => a.type)).toEqual(['message']);
        expect(addTop.payload[0].parameters).toEqual({
          type: 'error', title: 'ERROR_TITLE_NOT_FOUND', message: 'ERROR_MESSAGE_NOT_FOUND'
        });
      });
    });

    describe('values sent with the screen request (#934)', () => {
      const text = (view, id, value) => ({
        address: { view, component: id },
        attributes: { id, component: 'text' },
        model: { values: [{ value, label: value, selected: true }] },
        storedModel: { values: [{ value, label: value, selected: true }] }
      });
      const load = async (...fresh) => {
        jest.spyOn(window, 'fetch').mockResolvedValue({ status: 500, message: 'ERR' });
        await screenThunks.loadScreen('base', 'op', (k) => k, ...fresh)(dispatch, () => ({
          settings: {},
          components: { Menu: text('base', 'Menu', 'm'), Name: text('report', 'Name', 'leaked') }
        }));
        return JSON.parse(window.fetch.mock.calls[0][1].body);
      };

      it('sends every value plus the fresh flag to a fresh screen, so the server can keep the criteria', async () => {
        const sent = await load(true);
        expect(sent.Menu).toBe('m');
        expect(sent.Name).toBe('leaked');
        expect(sent.freshScreen).toBe(true);
      });

      it('groups the values of the base view on a fresh screen, so the server gives them to the new screen (#998)', async () => {
        const sent = await load(true);
        expect(sent.baseView).toEqual({ Menu: 'm' });
      });

      it('sends every value without the fresh flag otherwise', async () => {
        const sent = await load();
        expect(sent.Name).toBe('leaked');
        expect(sent).not.toHaveProperty('freshScreen');
        expect(sent).not.toHaveProperty('baseView');
      });
    });

    it('keeps the values of the criteria with keep-on-reload in the tab and sends them again on a reload (#993)', async () => {
      window.sessionStorage.clear();
      const answer = selected => ({
        ok: true,
        json: async () => ({
          structure: {}, messages: [], screen: {},
          components: [{id: 'IdeTsk.selected', controller: {component: 'hidden', keepOnReload: true}, model: {selected}}]
        })
      });
      const getState = () => ({ settings: { token: 'TOK' }, components: {} });
      jest.spyOn(window, 'fetch').mockResolvedValueOnce(answer([9013])).mockResolvedValueOnce(answer([9013]));

      await screenThunks.loadScreen('base', 'scheduler-task', (k) => k)(dispatch, getState);
      await screenThunks.loadScreen('base', 'scheduler-task', (k) => k)(dispatch, getState);

      expect(JSON.parse(window.fetch.mock.calls[0][1].body)).not.toHaveProperty('IdeTsk.selected');
      expect(JSON.parse(window.fetch.mock.calls[1][1].body)['IdeTsk.selected']).toBe(9013);
      window.sessionStorage.clear();
    });

    it('dispatches response.actions on initial screen load', async () => {
      jest.spyOn(window, 'fetch').mockResolvedValue({
        ok: true,
        json: async () => ({
          structure: {},
          components: [],
          messages: [],
          screen: {},
          actions: [
            {
              type: 'message',
              parameters: {
                type: 'error',
                title: 'Initial load failed',
                message: 'Backend action should be shown'
              }
            }
          ]
        })
      });

      await screenThunks.loadScreen('view-a', 'option-a', (key) => key)(dispatch, () => ({
        settings: { token: 'TOK' },
        components: {}
      }));

      const actionDispatch = dispatch.mock.calls
        .map(a => a[0])
        .find(a => a?.type === ADD_ACTIONS_TOP && a.payload?.[0]?.type === 'message');

      expect(actionDispatch).toBeDefined();
      expect(actionDispatch.payload).toEqual([
        expect.objectContaining({
          type: 'message',
          parameters: expect.objectContaining({
            title: 'Initial load failed',
            message: 'Backend action should be shown'
          })
        })
      ]);
    });

    it('registers every component with the XML default selection next to the loaded one', async () => {
      jest.spyOn(window, 'fetch').mockResolvedValue({
        ok: true,
        json: async () => ({
          structure: {},
          components: [{
            id: 'CrtTst',
            model: { selected: [{ value: '1', label: '1' }], values: [], defaultValues: [{ value: 'xml', label: 'xml' }] },
            controller: { component: 'text' }
          }],
          messages: [],
          screen: {}
        })
      });
      const getState = () => ({ settings: { token: 'TOK' }, components: {} });

      await screenThunks.loadScreen('view-a', 'option-a', (key) => key)(dispatch, getState);

      const thunks = dispatch.mock.calls.map(a => a[0]).filter(a => typeof a === 'function');
      const inner = jest.fn();
      thunks.forEach(thunk => { try { thunk(inner, getState); } catch (e) { /* unrelated thunks */ } });
      const registered = inner.mock.calls.map(a => a[0]).find(a => a?.type === 'UPDATE_VIEW_COMPONENTS');

      const { model, storedModel, defaultModel } = registered.data.CrtTst;
      expect(model.values.filter(value => value.selected)).toEqual([{ value: '1', label: '1', selected: true }]);
      expect(storedModel.values).toEqual(model.values);
      expect(defaultModel.values.filter(value => value.selected)).toEqual([{ value: 'xml', label: 'xml', selected: true }]);
    });

    it('stores the skeleton structure with the attributes of the controllers of its components (#909)', async () => {
      jest.spyOn(window, 'fetch').mockResolvedValue({
        ok: true,
        json: async () => ({
          structure: { id: 'scr', elementType: 'Screen', elementList: [
            { id: 'Win', elementType: 'Window', elementList: [{ id: 'Tree', elementType: 'Grid', treegrid: true, elementList: [] }] }
          ] },
          components: [
            { id: 'Win', model: { values: [] }, controller: { label: 'Window', advancedOpen: true } },
            { id: 'Tree', model: { values: [] }, controller: { label: 'Tree', treegrid: true, columnModel: [] } }
          ],
          messages: [],
          screen: {}
        })
      });

      await screenThunks.loadScreen('view-skeleton', 'option-a', (key) => key)(dispatch, () => ({ settings: { token: 'TOK' }, components: {} }));

      const { structure } = ViewRegistry.get('view-skeleton');
      const win = structure.elementList[0];
      expect(win).toMatchObject({ id: 'Win', elementType: 'Window', label: 'Window' });
      expect(win).not.toHaveProperty('advancedOpen');
      expect(win.elementList[0]).toMatchObject({ id: 'Tree', elementType: 'TreeGrid', label: 'Tree' });
      expect(win.elementList[0]).not.toHaveProperty('columnModel');
    });

    it('forgets the remembered class changes of the previous screen when a screen is loaded', async () => {
      jest.spyOn(window, 'fetch').mockResolvedValue({
        ok: true,
        json: async () => ({ structure: {}, components: [], messages: [], screen: {} })
      });
      rememberClassChange('#previousScreenNode', 'hidden', 'remove');

      await screenThunks.loadScreen('view-a', 'option-a', (key) => key)(dispatch, () => ({
        settings: { token: 'TOK' },
        components: {}
      }));

      const node = document.createElement('div');
      node.id = 'previousScreenNode';
      node.className = 'hidden';
      document.body.appendChild(node);
      await Promise.resolve();
      expect(node.classList.contains('hidden')).toBe(true);
      clearClassChanges();
    });

    it('navega sin mensaje UI cuando el estado contiene componentes malformados sin address', async () => {
      const warnSpy = jest.spyOn(console, 'warn').mockImplementation(() => {});
      jest.spyOn(window, 'fetch').mockResolvedValue({
        ok: true,
        json: async () => ({
          structure: {},
          components: [],
          messages: [],
          screen: {}
        })
      });

      await screenThunks.loadScreen('view-a', 'option-a', (key) => key)(dispatch, () => ({
        settings: { token: 'TOK' },
        components: {
          malformed: {
            uid: 'broken-load-screen',
            attributes: { id: 'broken-load-screen', component: 'text' },
            model: { values: [{ value: 'bad', selected: true }] },
            storedModel: { values: [{ value: 'bad', selected: true }] },
            context: { view: 'broken-view' }
          }
        }
      }));

      const addTop = dispatch.mock.calls
        .map(a => a[0])
        .find(a => a?.type === ADD_ACTIONS_TOP && Array.isArray(a.payload) && a.payload.some(item => item?.type === 'message'));

      expect(addTop).toBeUndefined();
      expect(warnSpy).toHaveBeenCalledWith(
        expect.stringContaining('[AWE] Malformed component detected in selector:collectFormValues'),
        expect.objectContaining({
          componentUid: 'broken-load-screen',
          attributesId: 'broken-load-screen',
          view: 'broken-view'
        })
      );
    });
  });

  describe('getFileAction', () => {
    const flushPromises = () => new Promise(resolve => setTimeout(resolve, 0));

    it('accepts the action once the file is downloaded', async () => {
      const action = { type: 'get-file', parameters: {} };
      global.fetch.mockResolvedValue({
        headers: { get: () => 'file.txt' },
        blob: () => Promise.resolve(new Blob(['content']))
      });

      screenThunks.getFileAction(action)(dispatch, getState);
      await flushPromises();

      expect(download).toHaveBeenCalledWith(expect.any(Blob), 'file.txt');
      expect(dispatch).toHaveBeenCalledWith(expect.objectContaining({ type: 'ACCEPT_ACTION' }));
    });

    it('does not touch the DOM after the test has finished', async () => {
      const errors = [];
      const onError = (event) => { errors.push(event.message); event.preventDefault(); };
      window.addEventListener('error', onError);
      global.fetch.mockResolvedValue({
        headers: { get: () => 'file.txt' },
        blob: () => Promise.resolve(new Blob(['content']))
      });

      screenThunks.getFileAction({ type: 'get-file', parameters: {} })(dispatch, getState);
      await flushPromises();
      // What the next test's beforeEach does
      document.body.innerHTML = '';
      await new Promise(resolve => setTimeout(resolve, 150));
      window.removeEventListener('error', onError);

      expect(errors).toEqual([]);
    });

    it('logs the error and does not accept the action when the download fails', async () => {
      const action = { type: 'get-file', parameters: {} };
      const error = new Error('network down');
      const consoleError = jest.spyOn(console, 'error').mockImplementation(() => {});
      global.fetch.mockRejectedValue(error);

      screenThunks.getFileAction(action)(dispatch, getState);
      await flushPromises();

      expect(consoleError).toHaveBeenCalledWith('Error downloading file:', error);
      expect(dispatch).not.toHaveBeenCalled();
    });
  });

  describe('buildComponent', () => {
    // #923: keep-criteria stores an unchecked checkbox as 0, which is not one of its options
    it.each(['checkbox', 'button-checkbox', 'radio'])('does not add a default value that is not the option of a %s', type => {
      const component = screenThunks.buildComponent('base', {
        id: 'ShowAll',
        controller: {id: 'ShowAll', component: type},
        model: {selected: [0], defaultValues: [0], values: [{value: '1', label: 'Show all'}]}
      }, {});

      expect(component.model.values).toEqual([{value: '1', label: 'Show all', selected: false}]);
      expect(component.defaultModel.values).toEqual([{value: '1', label: 'Show all', selected: false}]);
    });
  });

  afterEach(() => {
    jest.restoreAllMocks();
    delete global.fetch;
    delete window.fetch;
  });
});
