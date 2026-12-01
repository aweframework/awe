import { getFormValues } from '../../../../src/redux/selectors/form';
import { getModelValidation } from '../../../../src/redux/selectors/modelValidation';

describe('awe-react-client/test/js/redux/selectors/formSelectorsTest.js', () => {
  let warnSpy;

  beforeEach(() => {
    warnSpy = jest.spyOn(console, 'warn').mockImplementation(() => {});
  });

  afterEach(() => {
    jest.restoreAllMocks();
  });

  it('skips malformed components without blocking form value collection', () => {
    const state = {
      settings: {},
      components: {
        valid: {
          uid: 'valid-uid',
          address: { view: 'base', component: 'valid' },
          attributes: { id: 'valid', component: 'text' },
          model: { values: [{ value: 'ok', label: 'ok', selected: true }] },
          storedModel: { values: [{ value: 'ok', label: 'ok', selected: true }] }
        },
        malformed: {
          uid: 'broken-uid',
          attributes: { id: 'broken', component: 'text' },
          model: { values: [{ value: 'bad', selected: true }] },
          storedModel: { values: [{ value: 'bad', selected: true }] },
          context: { view: 'broken-view' }
        }
      }
    };

    expect(getFormValues(state)).toEqual({ valid: 'ok' });
    expect(warnSpy).toHaveBeenCalledWith(
      expect.stringContaining('[AWE] Malformed component detected in selector:collectFormValues'),
      expect.objectContaining({
        componentKey: 'malformed',
        componentUid: 'broken-uid',
        attributesId: 'broken',
        view: 'broken-view'
      })
    );
  });

  describe('radios of a group (#1004)', () => {
    const radio = (id, value, selected) => ({
      address: { view: 'base', component: id },
      attributes: { id, group: 'D_H', component: 'radio' },
      model: { values: [{ value, selected }] }
    });
    const stateOf = (...radios) => ({
      settings: {},
      components: Object.fromEntries(radios.map(component => [component.attributes.id, component]))
    });

    it.each([
      ['the first', [radio('D_H_D', 'D', true), radio('D_H_H', 'H', false)], 'D'],
      ['the last', [radio('D_H_D', 'D', false), radio('D_H_H', 'H', true)], 'H']
    ])('sends the value of the group when %s radio is checked, as AngularJS does', (_, radios, expected) => {
      expect(getFormValues(stateOf(...radios))).toMatchObject({ D_H: expected });
    });

    it('sends the group empty when no radio is checked, and keeps the value of each radio', () => {
      expect(getFormValues(stateOf(radio('D_H_D', 'D', false), radio('D_H_H', 'H', false))))
        .toEqual({ D_H: null, D_H_D: null, D_H_H: null });
      expect(warnSpy).not.toHaveBeenCalled();
    });
  });

  it('skips malformed components in model validation checks', () => {
    const state = {
      settings: {},
      components: {
        valid: {
          address: { view: 'base', component: 'valid' },
          attributes: { id: 'valid', component: 'text', checkEmpty: true },
          model: { values: [{ value: 'changed', label: 'changed', selected: true }] },
          storedModel: { values: [{ value: 'initial', label: 'initial', selected: true }] }
        },
        malformed: {
          uid: 'broken-validation',
          attributes: { id: 'broken', component: 'text', checkEmpty: true },
          model: { values: [{ value: 'ignored', selected: true }] },
          storedModel: { values: [{ value: 'ignored', selected: true }] },
          context: { view: 'validation-view' }
        }
      }
    };

    expect(getModelValidation(state)).toEqual({
      isEmptyModel: false,
      isUpdatedModel: true,
      isUnchangedModel: false
    });
    expect(warnSpy).toHaveBeenCalledWith(
      expect.stringContaining('[AWE] Malformed component detected in selector:getModelValidation'),
      expect.objectContaining({
        componentKey: 'malformed',
        componentUid: 'broken-validation',
        attributesId: 'broken',
        view: 'validation-view'
      })
    );
  });

  describe('address of the grid cell that calls an action (#341)', () => {
    const view = 'base';
    const gridState = (selected) => ({
      settings: {},
      components: {
        grid: {
          address: { view, component: 'grid' },
          attributes: { id: 'grid', component: 'grid', columnModel: [{ name: 'Col1', sendable: true }] },
          model: { values: [1, 2, 3].map(id => ({ id, Col1: `V${id}`, selected: selected.includes(id) })) },
          storedModel: { values: [] }
        }
      }
    });

    it('adds the column of the caller cell and takes its row', () => {
      const values = getFormValues(gridState([1]), false, (o) => o, { view, component: 'grid', row: 2, column: 'Col1' });

      expect(values['grid.selectedRowAddress']).toEqual({ view, component: 'grid', row: 2, column: 'Col1' });
    });

    it('adds the column when the row of the cell is the selected one', () => {
      const values = getFormValues(gridState([2]), false, (o) => o, { view, component: 'grid', row: 2, column: 'Col1' });

      expect(values['grid.selectedRowAddress']).toEqual({ view, component: 'grid', row: 2, column: 'Col1' });
    });

    it('keeps the address of the selected rows when the caller is not a cell of the grid', () => {
      const state = gridState([1]);
      expect(getFormValues(state, false, (o) => o, { view, component: 'button' })['grid.selectedRowAddress'])
        .toEqual({ view, component: 'grid', row: 1 });
      expect(getFormValues(state)['grid.selectedRowAddress']).toEqual({ view, component: 'grid', row: 1 });
      expect(getFormValues(state, false, (o) => o, { view, component: 'grid', row: 3 })['grid.selectedRowAddress'])
        .toEqual({ view, component: 'grid', row: 1 });
    });
  });
});
