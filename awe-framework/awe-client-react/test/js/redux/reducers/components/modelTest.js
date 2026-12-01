import ComponentRegistry from '../../../../../src/redux/registry/ComponentRegistry';
import {
  getRestoredModel,
  getRestoreModelComponent,
  getSelectedUpdate,
  keepModelComponent,
  resetModel,
  restoreModelComponent,
  updateComponentData,
  updateModel,
  updateModelAction,
  updateSelected,
  updateSelectedComponent
} from '../../../../../src/redux/reducers/components/model';
import {getMergedComponent} from '../../../../../src/redux/reducers/components/stateHelpers';

const address = {view: 'base', component: 'grid'};
const selectAddress = {view: 'base', component: 'sel'};
const options = [{value: 'a', label: 'A'}, {value: 'b', label: 'B'}, {value: 'c', label: 'C'}];

const gridComponent = () => ({
  address,
  attributes: {columnModel: [{name: 'label'}], error: 'old'},
  model: {values: [{id: 1, label: 'a'}, {id: 2, label: 'b'}]}
});

const selectComponent = () => ({
  address: selectAddress,
  attributes: {},
  model: {values: options.map(option => ({...option, selected: option.value === 'a'}))}
});

const get = (id, state) => getMergedComponent(id, state);
const selectedValues = (id, state) => get(id, state).model.values.filter(value => value.selected).map(value => value.value);

describe('awe-react-client/test/js/redux/reducers/components/modelTest.js', () => {
  beforeEach(() => {
    ComponentRegistry.clearAll();
    ComponentRegistry.register('grid', gridComponent());
    ComponentRegistry.register('sel', selectComponent());
  });

  describe('updateComponentData', () => {
    it('returns the state when there is no component id', () => {
      const state = {};

      expect(updateComponentData(state, null, {attributes: {}}, {})).toBe(state);
    });

    it('registers a full component and keeps the deltas against the base', () => {
      const data = {address: {view: 'base', component: 'new'}, attributes: {title: 'T'}, model: {values: [{value: 1}]}};

      const state = updateComponentData({}, 'new', data, {});

      expect(ComponentRegistry.get('new')).toBeDefined();
      expect(get('new', state).attributes.title).toBe('T');
      expect(get('new', state).model.values).toEqual([{value: 1}]);
    });

    it('applies a partial update to the state entry', () => {
      const state = updateComponentData({}, 'grid', {attributes: {title: 'X'}}, {});

      expect(get('grid', state).attributes.title).toBe('X');
    });
  });

  describe('updateModel', () => {
    it('updates the model of a component and flags it as changed', () => {
      const state = updateModel({}, selectAddress, {values: [{value: 'z', label: 'Z'}]});

      expect(get('sel', state).model.values).toEqual([{value: 'z', label: 'Z'}]);
      expect(get('sel', state).model.changed).toBe(true);
    });

    it('updates a grid model, bumping its version', () => {
      const state = updateModel({}, address, {values: [{id: 3, label: 'c'}]});

      expect(get('grid', state).model.values).toEqual([{id: 3, label: 'c'}]);
      expect(get('grid', state).model.modelVersion).toBe(1);
      expect(get('grid', state).attributes.error).toBeNull();
    });

    it('updates the whole radio group when the component is a grouped radio', () => {
      ComponentRegistry.register('r1', {address: {view: 'base', component: 'r1'}, attributes: {group: 'g', component: 'radio'}, model: {values: [{value: 'r1'}]}});
      ComponentRegistry.register('r2', {address: {view: 'base', component: 'r2'}, attributes: {group: 'g', component: 'radio'}, model: {values: [{value: 'r2'}]}});

      const state = updateModel({}, {view: 'base', component: 'r1'}, {values: [{value: 'r2'}]});

      expect(selectedValues('r1', state)).toEqual([]);
      expect(selectedValues('r2', state)).toEqual(['r2']);
    });
  });

  describe('selection', () => {
    it('updateSelectedComponent flags the selected options', () => {
      const update = updateSelectedComponent({}, get('sel', {}).model.values, selectAddress, ['b']);

      expect(selectedValues('sel', update)).toEqual(['b']);
    });

    // The value of a checkbox (a switch) set from outside, as a launcher filling it from a grid row (#793 S19): its only
    // value is the checked one, so 1 checks it and 0 leaves it unchecked, keeping the checked value
    it.each(['checkbox', 'button-checkbox'])('updateSelectedComponent checks a %s for its value and unchecks it for any other', (type) => {
      ComponentRegistry.register('chk', {
        address: {view: 'base', component: 'chk'},
        attributes: {component: type, style: 'switch'},
        model: {values: [{value: '1', label: '1', selected: true}]}
      });

      const off = updateSelectedComponent({}, get('chk', {}).model.values, {view: 'base', component: 'chk'}, [0]);
      expect(get('chk', off).model.values).toEqual([{value: '1', label: '1', selected: false}]);

      const on = updateSelectedComponent(off, get('chk', off).model.values, {view: 'base', component: 'chk'}, [1]);
      expect(get('chk', on).model.values).toEqual([{value: '1', label: '1', selected: true}]);
    });

    it('updateSelectedComponent returns null when nothing changes', () => {
      expect(updateSelectedComponent({}, get('sel', {}).model.values, selectAddress, ['a'])).toBeNull();
    });

    it('getSelectedUpdate selects the rows of a grid', () => {
      const update = getSelectedUpdate({}, address, {selected: 2});

      expect(get('grid', update).model.values.map(row => !!row.selected)).toEqual([false, true]);
    });

    it('getSelectedUpdate selects on a component', () => {
      const update = getSelectedUpdate({}, selectAddress, {selected: ['c']});

      expect(selectedValues('sel', update)).toEqual(['c']);
    });

    it('updateSelected merges the update into the state', () => {
      const state = updateSelected({other: {x: 1}}, selectAddress, {selected: ['b']});

      expect(state.other).toEqual({x: 1});
      expect(selectedValues('sel', state)).toEqual(['b']);
    });

    it('getSelectedUpdate ignores a component that is not on the screen', () => {
      const debug = jest.spyOn(console, 'debug').mockImplementation(() => {});
      const state = {other: {x: 1}};

      expect(getSelectedUpdate(state, {view: 'base', component: 'missing'}, {selected: ['a']})).toBeNull();
      expect(debug).toHaveBeenCalled();
      debug.mockRestore();
    });

    it('updateSelected returns the same state when nothing changes', () => {
      const state = {};

      expect(updateSelected(state, selectAddress, {selected: ['a']})).toBe(state);
    });
  });

  describe('keep, restore and reset', () => {
    it('keeps a snapshot that restore goes back to', () => {
      const kept = keepModelComponent({}, 'grid', {}, true);
      const changed = updateModel(kept, address, {values: [{id: 9, label: 'z'}]});

      const restored = restoreModelComponent(changed, 'grid', {}, true);

      expect(get('grid', restored).model.values).toEqual([{id: 1, label: 'a'}, {id: 2, label: 'b'}]);
      expect(get('grid', restored).model.changed).toBe(false);
    });

    it('stores the initial snapshot as the default model', () => {
      const state = keepModelComponent({}, 'sel', {}, true);

      expect(get('sel', state).defaultModel.values).toEqual(get('sel', {}).model.values);
    });

    it('stores the given default model with the initial snapshot', () => {
      const defaultModel = {values: [{value: 'c', label: 'C', selected: true}]};

      const state = keepModelComponent({}, 'sel', {}, true, defaultModel);

      expect(get('sel', state).defaultModel.values).toEqual(defaultModel.values);
    });

    it('restore goes back to the default selection keeping the current options', () => {
      const kept = keepModelComponent({}, 'sel', {}, true);
      const changed = updateSelected(kept, selectAddress, {selected: ['b']});

      const restored = restoreModelComponent(changed, 'sel', {});

      expect(selectedValues('sel', restored)).toEqual(['a']);
      expect(get('sel', restored).model.values.map(value => value.value)).toEqual(['a', 'b', 'c']);
    });

    it('restore-target goes back to the first loaded model', () => {
      const kept = keepModelComponent({}, 'sel', {}, true);
      const changed = updateSelected(kept, selectAddress, {selected: ['b']});

      const restored = restoreModelComponent(changed, 'sel', {}, true);

      expect(selectedValues('sel', restored)).toEqual(['a']);
    });

    it('getRestoreModelComponent operates on the state entry when the component is not registered', () => {
      const state = {other: {storedModel: {values: [{value: 1}]}, model: {values: [{value: 2}]}}};

      expect(getRestoreModelComponent(state, 'other', {}, true).other.model).toEqual({values: [{value: 1}], changed: false});
      expect(getRestoreModelComponent({}, 'other', {})).toEqual({});
    });

    it('getRestoredModel uses the stored model for a grid, the initial restore and no default model', () => {
      const stored = {values: [{value: 'x'}]};
      const model = {values: [{value: 'y'}]};

      expect(getRestoredModel({storedModel: stored, model}, false)).toBe(stored);
      expect(getRestoredModel({model, defaultModel: {values: []}}, true)).toBe(model);
      expect(getRestoredModel({model, attributes: {columnModel: []}, defaultModel: {values: []}}, false)).toBe(model);
    });

    it('getRestoredModel adds the defaults that are no longer among the options', () => {
      const component = {
        model: {values: [{value: 'a'}]},
        defaultModel: {values: [{value: 'a', selected: true}, {value: 'q', selected: true}, {value: 'r'}]}
      };

      expect(getRestoredModel(component, false).values).toEqual([
        {value: 'a', selected: true},
        {value: 'q', selected: true}
      ]);
    });

    it('resets a component to unselected values', () => {
      const state = resetModel({}, selectAddress, {}, {});

      expect(selectedValues('sel', state)).toEqual([]);
      expect(get('sel', state).model.changed).toBe(true);
    });

    it('resets a grid to an empty model and clears its error', () => {
      const state = resetModel({}, address, {}, {});

      expect(get('grid', state).model).toMatchObject({values: [], page: 1, total: 1, records: 0, changed: true});
      expect(get('grid', state).attributes.error).toBeNull();
    });

    it('resets an unregistered component on its state entry', () => {
      const state = resetModel({other: {model: {values: [{value: 1, selected: true}]}}}, {view: 'base', component: 'other'}, {}, {});

      expect(state.other.model.values).toEqual([{value: 1, selected: false}]);
    });
  });

  describe('updateModelAction', () => {
    it('updates the model of the address', () => {
      const state = updateModelAction({}, {address: selectAddress, data: {values: [{value: 'z'}]}}, {});

      expect(get('sel', state).model.values).toEqual([{value: 'z'}]);
    });

    it('updates the selection when only selected comes in the data', () => {
      const state = updateModelAction({}, {address: selectAddress, data: {selected: ['b']}}, {});

      expect(selectedValues('sel', state)).toEqual(['b']);
    });

    it('selects the option of a numeric value keeping the options (a launcher filled from a grid cell)', () => {
      ComponentRegistry.register('sta', {
        address: {view: 'base', component: 'sta'},
        attributes: {component: 'select'},
        model: {values: [{value: '0', label: 'No'}, {value: '1', label: 'Yes'}]}
      });

      const state = updateModelAction({}, {address: {view: 'base', component: 'sta'}, data: {selected: 1}}, {});

      expect(get('sta', state).model.values).toEqual([
        {value: '0', label: 'No', selected: false},
        {value: '1', label: 'Yes', selected: true}
      ]);
    });

    describe('a select keeps its options when the value is none of them', () => {
      const staAddress = {view: 'base', component: 'sta'};
      const register = (component, values) => ComponentRegistry.register('sta', {
        address: staAddress, attributes: {component}, model: {values}
      });
      const stored = [{value: '0', label: 'No'}, {value: '1', label: 'Yes', selected: true}];

      it.each(['select', 'select-multiple'])('unselects the options of a %s with an empty value (a row without value)', component => {
        register(component, stored);

        [null, undefined, '', []].forEach(selected => {
          const state = updateModelAction({}, {address: staAddress, data: {selected}}, {});

          expect(get('sta', state).model.values).toEqual([
            {value: '0', label: 'No', selected: false},
            {value: '1', label: 'Yes', selected: false}
          ]);
        });
      });

      it('unselects the options with a value that is none of them', () => {
        register('select', stored);

        const state = updateModelAction({}, {address: staAddress, data: {selected: 'x'}}, {});

        expect(get('sta', state).model.values).toEqual([
          {value: '0', label: 'No', selected: false},
          {value: '1', label: 'Yes', selected: false}
        ]);
      });

      it('selects an option again after an empty value (new, then edit a row)', () => {
        register('select', stored);

        const emptied = updateModelAction({}, {address: staAddress, data: {selected: null}}, {});
        const state = updateModelAction(emptied, {address: staAddress, data: {selected: 0}}, {});

        expect(selectedValues('sta', state)).toEqual(['0']);
        expect(get('sta', state).model.values.map(value => value.label)).toEqual(['No', 'Yes']);
      });

      it('keeps the value of a select whose options are not loaded yet, for the fill to select it', () => {
        register('select', []);

        const state = updateModelAction({}, {address: staAddress, data: {selected: 'en-GB'}}, {});

        expect(get('sta', state).model.values).toEqual([{value: 'en-GB', selected: true}]);
      });
    });

    it('selects the radio of a numeric value in a group', () => {
      ComponentRegistry.register('r1', {address: {view: 'base', component: 'r1'}, attributes: {group: 'g', component: 'radio'}, model: {values: [{value: '1'}]}});
      ComponentRegistry.register('r2', {address: {view: 'base', component: 'r2'}, attributes: {group: 'g', component: 'radio'}, model: {values: [{value: '2'}]}});

      const state = updateModelAction({}, {address: {view: 'base', component: 'r1'}, data: {selected: 2}}, {});

      expect(selectedValues('r1', state)).toEqual([]);
      expect(selectedValues('r2', state)).toEqual(['2']);
    });

    it('ignores a selection on a component that is not on the screen', () => {
      jest.spyOn(console, 'debug').mockImplementation(() => {});
      const state = {sel: {model: {values: options}}};

      expect(updateModelAction(state, {address: {view: 'base', component: 'missing'}, data: {selected: ['a']}}, {})).toBe(state);
      expect(updateModelAction(state, {address: {view: 'base', component: 'missing'}, data: {values: options, selected: ['a']}}, {})).toBe(state);
      console.debug.mockRestore();
    });

    it('updates the model and then the selection', () => {
      const state = updateModelAction({}, {address: selectAddress, data: {values: options, selected: ['c']}}, {});

      expect(selectedValues('sel', state)).toEqual(['c']);
    });

    it('updates a cell model through the address type', () => {
      const cell = {...address, row: 2, column: 'label'};

      const state = updateModelAction({}, {address: cell, data: {values: 'z'}}, {});

      expect(get('grid', state).model.values[1].label).toEqual({value: 'z', label: 'z'});
    });

    it('refreshes the cells of a grid when the settings are falsy', () => {
      ComponentRegistry.clearAll();
      ComponentRegistry.register('grid', {
        address,
        attributes: {id: 'id', columnModel: [{name: 'label', component: 'select', model: {values: [{value: 'a', label: 'A'}]}}]},
        model: {values: [{id: 1, label: 'a'}]}
      });
      ComponentRegistry.register('grid-1-label', {address: {...address, row: 1, column: 'label'}, attributes: {}, model: {values: []}});

      const state = updateModelAction({}, {address, data: {values: [{id: 1, label: 'a'}]}}, null);

      expect(get('grid-1-label', state).model.changed).toBe(true);
    });

    it('updates a column model through the address type', () => {
      const state = updateModelAction({}, {address: {...address, column: 'label'}, data: {values: [{value: 1}]}}, {});

      expect(get('grid', state).attributes.columnModel[0].model.values).toEqual([{value: 1}]);
    });

    it('refreshes the footer of a grid with totals', () => {
      ComponentRegistry.register('totals', {
        address: {view: 'base', component: 'totals'},
        attributes: {showTotals: true, columnModel: [{name: 'amount', summaryType: 'sum'}]},
        model: {values: [{id: 1, amount: 1}]}
      });

      const state = updateModelAction({}, {
        address: {view: 'base', component: 'totals'},
        data: {values: [{id: 1, amount: 2}, {id: 2, amount: 3}]}
      }, {});

      expect(get('totals', state).model.footer).toEqual({amount: {label: '5', value: 5}});
    });
  });

  // As the AngularJS client does, even when the select is in a tab that is not shown (#1024)
  describe('a non-optional select selects its first option when it has no value', () => {
    const reqAddress = {view: 'base', component: 'req'};
    const unselected = () => options.map(option => ({...option}));
    const register = (attributes, values = unselected()) =>
      updateComponentData({}, 'req', {address: reqAddress, attributes: {component: 'select', ...attributes}, model: {values}});

    it('selects the first option when the component is registered', () => {
      const state = register({optional: false});

      expect(selectedValues('req', state)).toEqual(['a']);
    });

    it('selects the first option when its options are loaded', () => {
      const registered = register({optional: false}, []);

      const state = updateModel(registered, reqAddress, {values: unselected()});

      expect(selectedValues('req', state)).toEqual(['a']);
    });

    it.each([null, 'x'])('selects the first option when the value set is %s', selected => {
      const registered = register({optional: false}, options.map(option => ({...option, selected: option.value === 'b'})));

      const state = updateModelAction(registered, {address: reqAddress, data: {selected}}, {});

      expect(selectedValues('req', state)).toEqual(['a']);
    });

    it('keeps the selected option', () => {
      const state = register({optional: false}, options.map(option => ({...option, selected: option.value === 'c'})));

      expect(selectedValues('req', state)).toEqual(['c']);
    });

    it.each([
      ['an optional select', {optional: true}],
      ['a select without the optional attribute', {}],
      ['a non-optional multiple select', {optional: false, component: 'select-multiple'}]
    ])('leaves %s without value', (name, attributes) => {
      const state = register(attributes);

      expect(selectedValues('req', state)).toEqual([]);
    });
  });
});
