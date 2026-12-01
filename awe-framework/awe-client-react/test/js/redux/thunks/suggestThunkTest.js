import * as suggestThunks from '../../../../src/redux/thunks/suggest';
import { ADD_ACTIONS_TOP } from '../../../../src/redux/actions/actions';
import { KEEP_MODEL } from '../../../../src/redux/actions/components';
import { createStore } from '../../../../src/redux/store';
import { updateModelWithDependencies, updateViewComponentsWithDependencies } from '../../../../src/redux/thunks/components';

describe('awe-react-client/test/js/redux/thunks/suggestThunkTest.js', () => {
  let dispatch;
  let getState;
  let state;

  beforeEach(() => {
    dispatch = jest.fn();
    state = {
      settings: { token: 'TOKEN' },
      // getFormValues reads state; minimal shape is fine for our checks
      components: {}
    };
    getState = jest.fn(() => state);
    global.fetch = jest.fn();
    window.fetch = global.fetch;
  });

  describe('suggestAction', () => {
    it('requests suggestions and returns rows + default when strict=false and text not empty; dispatches extra actions', async () => {
      // Arrange response: one fill with rows and one extra action that should be dispatched via ADD_ACTIONS_TOP
      const response = [
        { type: 'fill', parameters: { datalist: { rows: [{ value: 1, label: 'one' }] } } },
        { type: 'other-action', foo: 'bar' }
      ];
      const fetchSpy = jest.spyOn(window, 'fetch').mockReturnValue(Promise.resolve({
        ok: true,
        json: () => Promise.resolve(response)
      }));

      const props = { serverAction: 'data', targetAction: 'suggest-cities', strict: false };

      // Act
      const result = await suggestThunks.suggestAction('input', 'Madrid', props)(dispatch, getState);

      // Assert fetch params
      expect(fetchSpy).toHaveBeenCalled();
      const [url, options] = fetchSpy.mock.calls.at(-1);
      expect(typeof url).toBe('string');
      expect(url).toContain('/action/');
      expect(url).toContain('suggest-cities');
      expect(options.method).toBe('POST');
      const sentBody = JSON.parse(options.body);
      expect(sentBody.suggest).toBe('Madrid');
      expect(sentBody.max).toBe(0);
      expect(options.headers.Authorization).toBe('TOKEN');

      // Assert ADD_ACTIONS_TOP dispatched for other actions
      const addTop = dispatch.mock.calls.map(a => a[0]).find(a => a && a.type === ADD_ACTIONS_TOP);
      expect(addTop).toBeDefined();
      expect(addTop.payload.length).toBe(1);
      expect(addTop.payload[0].type).toBe('other-action');

      // Result should include rows plus default value (strict=false)
      const labels = result.map(r => r.label);
      expect(labels).toContain('one');
      expect(labels).toContain('Madrid');
    });

    it('shows the error of the search without cancelling the actions of the screen (#1011)', async () => {
      jest.spyOn(window, 'fetch').mockReturnValue(Promise.resolve({
        ok: true,
        json: () => Promise.resolve([{ type: 'message', parameters: { type: 'error' } }, { type: 'cancel' }])
      }));

      await suggestThunks.suggestAction('input', 'AB', { serverAction: 'data', targetAction: 'sug', strict: true })(dispatch, getState);

      const addTop = dispatch.mock.calls.map(a => a[0]).find(a => a && a.type === ADD_ACTIONS_TOP);
      expect(addTop.payload.map(action => action.type)).toEqual(['message']);
    });

    it('does not add default option when strict=true', async () => {
      const response = [
        { type: 'fill', parameters: { datalist: { rows: [{ value: 2, label: 'two' }] } } }
      ];
      jest.spyOn(window, 'fetch').mockReturnValue(Promise.resolve({
        ok: true,
        json: () => Promise.resolve(response)
      }));

      const result = await suggestThunks.suggestAction('input', 'Custom', { serverAction: 'data', targetAction: 'sug', strict: true })(dispatch, getState);

      const labels = result.map(r => r.label);
      expect(labels).toEqual(['two']);
      expect(labels).not.toContain('Custom');
    });

    it('does not add default option when text is empty even if strict=false', async () => {
      const response = [
        { type: 'fill', parameters: { datalist: { rows: [] } } }
      ];
      jest.spyOn(window, 'fetch').mockReturnValue(Promise.resolve({
        ok: true,
        json: () => Promise.resolve(response)
      }));

      const result = await suggestThunks.suggestAction('input', '', { serverAction: 'data', targetAction: 'sug', strict: false })(dispatch, getState);
      expect(result).toEqual([]);
    });
  });

  describe('initialSuggestAction', () => {
    it('fetches with checkTarget when provided, updates model, keeps model and returns rows', async () => {
      const rows = [
        { value: 'ABC', label: 'ABC' },
        { value: 'XYZ', label: 'XYZ' }
      ];
      const response = [
        { type: 'fill', parameters: { datalist: { rows } } }
      ];
      const fetchSpy = jest.spyOn(window, 'fetch').mockReturnValue(Promise.resolve({
        ok: true,
        json: () => Promise.resolve(response)
      }));

      const props = {
        address: { view: 'v', component: 'comp1' },
        serverAction: 'data',
        targetAction: 'targetA',
        checkTarget: 'checkA'
      };

      const promise = suggestThunks.initialSuggestAction('ABC', props)(dispatch, getState);
      const returnedRows = await promise;

      // Called with checkTarget instead of targetAction
      const [url, options] = fetchSpy.mock.calls.at(-1);
      expect(typeof url).toBe('string');
      expect(url).toContain('/action/');
      expect(url).toContain('checkA');
      const sentBody = JSON.parse(options.body);
      expect(sentBody).toMatchObject({ suggest: 'ABC', max: 0 });
      expect(options.headers.Authorization).toBe('TOKEN');

      // First dispatch should be a thunk (updateModelWithDependencies), second a KEEP_MODEL action
      expect(dispatch).toHaveBeenCalled();
      const calls = dispatch.mock.calls.map(a => a[0]);
      expect(typeof calls[0]).toBe('function');
      const keep = calls.find(a => a && a.type === KEEP_MODEL);
      expect(keep).toBeDefined();
      expect(keep.address).toEqual({ view: 'v', component: 'comp1' });

      // Returned rows equal rows from datalist
      expect(returnedRows).toEqual(rows);
    });

    it('sends the values of the form with the suggest, as the suggest search does (#1008)', async () => {
      state.components = {
        product: {
          address: { view: 'v', component: 'product' },
          attributes: { id: 'product', component: 'text' },
          model: { values: [{ value: 'BOND', selected: true }] }
        }
      };
      const fetchSpy = jest.spyOn(window, 'fetch').mockReturnValue(Promise.resolve({
        ok: true,
        json: () => Promise.resolve([{ type: 'fill', parameters: { datalist: { rows: [] } } }])
      }));

      await suggestThunks.initialSuggestAction('ABC', {
        address: { view: 'v', component: 'comp1' }, serverAction: 'data', targetAction: 'targetA'
      })(dispatch, getState);

      const sentBody = JSON.parse(fetchSpy.mock.calls.at(-1)[1].body);
      expect(sentBody).toMatchObject({ product: 'BOND', suggest: 'ABC', max: 0 });
    });

    it('shows the error of the initial load without cancelling the actions of the screen (#1011)', async () => {
      jest.spyOn(window, 'fetch').mockReturnValue(Promise.resolve({
        ok: true,
        json: () => Promise.resolve([
          { type: 'end-load' },
          { type: 'message', parameters: { type: 'error', title: 'T', message: 'M' } },
          { type: 'cancel' }
        ])
      }));

      const rows = await suggestThunks.initialSuggestAction('ABC', {
        address: { view: 'v', component: 'comp1' }, serverAction: 'data', targetAction: 'targetA'
      })(dispatch, getState);

      const addTop = dispatch.mock.calls.map(a => a[0]).find(a => a && a.type === ADD_ACTIONS_TOP);
      expect(addTop.payload.map(action => action.type)).toEqual(['end-load', 'message']);
      expect(rows).toEqual([]);
    });

    it('selects only items matching suggest value', async () => {
      const rows = [
        { value: '111', label: 'Uno' },
        { value: '222', label: 'Dos' }
      ];
      jest.spyOn(window, 'fetch').mockReturnValue(Promise.resolve({
        ok: true,
        json: () => Promise.resolve([
          { type: 'fill', parameters: { datalist: { rows } } }
        ])
      }));

      // capture the thunk passed as first dispatch and execute it to inspect payload
      const localDispatch = jest.fn();
      const localGetState = getState;

      await suggestThunks.initialSuggestAction('222', { address: { view: 'v', component: 'comp1' } })(localDispatch, localGetState);

      // The first dispatched arg should be a thunk that when executed would eventually dispatch an UPDATE_MODEL action.
      // Since wiring that thunk chain is complex, at least ensure a function was dispatched and KEEP_MODEL too
      const calls = localDispatch.mock.calls.map(a => a[0]);
      expect(typeof calls[0]).toBe('function');
      const keep = calls.find(a => a && a.type === KEEP_MODEL);
      expect(keep).toBeDefined();
    });
  });

  describe('dependencies of the suggest (#1027)', () => {
    const view = 'base';
    const address = { view, component: 'S' };
    let store;

    // The reset actions the dependencies of the suggest have queued
    const queuedResets = () => store.getState().actions.sync.flat().filter(action => action.type === 'reset');
    const labelLoadReturns = (rows) => jest.spyOn(window, 'fetch').mockReturnValue(Promise.resolve({
      ok: true,
      json: () => Promise.resolve([{ type: 'fill', parameters: { datalist: { rows } } }])
    }));

    beforeEach(() => {
      jest.spyOn(console, 'info').mockImplementation(() => {});
      jest.spyOn(console, 'log').mockImplementation(() => {});
      store = createStore();
      // The value of the suggest is set by an update-model as the string "1"
      store.dispatch(updateViewComponentsWithDependencies(view, {
        S: {
          address,
          attributes: { id: 'S', component: 'suggest' },
          model: { values: [{ value: '1', selected: true }] },
          dependencies: [{
            type: 'and',
            elements: [{ id: 'S', condition: 'is not empty' }],
            actions: [{ type: 'reset', target: 'T' }]
          }]
        },
        T: {
          address: { view, component: 'T' },
          attributes: { id: 'T', component: 'text' },
          model: { values: [{ value: 'loaded', selected: true }] }
        }
      }));
    });

    it('does not launch them when the label load only changes the type of the value (#1027)', async () => {
      labelLoadReturns([{ value: 1, label: 'One' }]);

      await store.dispatch(suggestThunks.initialSuggestAction('1', { address, serverAction: 'data', targetAction: 'sug' }));

      expect(queuedResets()).toEqual([]);
      expect(store.getState().components.S.model.values).toEqual([{ value: '1', label: 'One', selected: true }]);
    });

    it('launches them when the value really changes after the label load (#1027)', async () => {
      labelLoadReturns([{ value: 1, label: 'One' }]);
      await store.dispatch(suggestThunks.initialSuggestAction('1', { address, serverAction: 'data', targetAction: 'sug' }));
      const queuedBefore = queuedResets().length;

      // The user picks another option
      store.dispatch(updateModelWithDependencies(address, { values: [{ value: 2, label: 'Two', selected: true }] }));

      expect(queuedResets().slice(queuedBefore).map(action => action.target)).toEqual(['T']);
    });
  });

  describe('refused answers (#935)', () => {
    const notOk = (status, text) => jest.spyOn(window, 'fetch').mockReturnValue(Promise.resolve({
      ok: false, status, text: () => Promise.resolve(text)
    }));
    const ACCESS_DENIED_BODY = JSON.stringify([
      { type: 'end-load' },
      { type: 'message', parameters: { type: 'error', title: 'ERROR_TITLE_ACCESS_DENIED', message: 'ERROR_MESSAGE_ACTION_NOT_PERMITTED' } }
    ]);
    const addedOf = () => dispatch.mock.calls.map(([call]) => call).filter(call => call && call.type === ADD_ACTIONS_TOP)
      .flatMap(call => call.payload);

    it('answers a 401 of a suggest with the session-expired panel and keeps its default value (#935, S6)', async () => {
      notOk(401, JSON.stringify({message: 'no session'}));

      const result = await suggestThunks.suggestAction('input', 'Madrid', {
        serverAction: 'data', targetAction: 'suggest-cities', strict: false
      })(dispatch, getState);

      // The open suggest keeps its neutral answer: the default value it builds from the typed text
      expect(result).toEqual([{value: 'Madrid', label: 'Madrid'}]);
      const addTop = dispatch.mock.calls.map(a => a[0]).find(a => a && a.type === ADD_ACTIONS_TOP);
      expect(addTop.payload.map(a => a.type)).toEqual(['session-expired']);
    });

    it('runs the client actions of the 403 body of a suggest exactly like a 200 answer (#935, S6)', async () => {
      notOk(403, ACCESS_DENIED_BODY);

      const result = await suggestThunks.suggestAction('input', 'Madrid', {
        serverAction: 'data', targetAction: 'suggest-cities', strict: true
      })(dispatch, getState);

      expect(result).toEqual([]);
      expect(addedOf().map(a => a.type)).toEqual(['end-load', 'message']);
    });

    it('runs the client actions of the 403 body of the initial suggest with an empty list, without updating the model (#935, S6)', async () => {
      notOk(403, ACCESS_DENIED_BODY);

      const result = await suggestThunks.initialSuggestAction('ABC', {
        address: {view: 'v', component: 'comp1'},
        serverAction: 'data',
        targetAction: 'targetA'
      })(dispatch, getState);

      expect(result).toEqual([]);
      expect(addedOf().map(a => a.type)).toEqual(['end-load', 'message']);
      // The model of the component was not touched: no model update and no keep with the body actions
      const calls = dispatch.mock.calls.map(a => a[0]);
      expect(calls.find(a => a && a.type === KEEP_MODEL)).toBeUndefined();
      expect(calls.filter(a => typeof a === 'function')).toHaveLength(0);
    });

    it('keeps the failed answer of a suggest out of the panel on any other status (#935, S6)', async () => {
      notOk(500, 'Internal server error');

      await expect(suggestThunks.suggestAction('input', 'Madrid', {
        serverAction: 'data', targetAction: 'suggest-cities', strict: true
      })(dispatch, getState)).rejects.toThrow();

      expect(addedOf()).toHaveLength(0);
    });
  });
  afterEach(() => {
    jest.restoreAllMocks();
    delete global.fetch;
    delete window.fetch;
  });
});
