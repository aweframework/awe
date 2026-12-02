import {DEFAULT_SETTINGS} from "../../../src/redux/actions/settings";
import React from "react";
import {renderWithProviders} from "../test-utils";
import AweSelect from "../../../src/criteria/AweSelect";
import {act, cleanup} from "@testing-library/react";

describe('awe-react-client/test/js/criteria/AweSelectRequiredDefaultTest.jsx', () => {
  afterEach(cleanup);

  const stateWith = (values) => ({
    settings: DEFAULT_SETTINGS,
    components: {
      select: {
        address: {component: 'select', view: 'report'},
        model: {values},
        attributes: {optional: false},
        validationRules: {},
        specificAttributes: {sort: []}
      }
    }
  });

  // Renders a non optional select and returns the values it leaves selected and the update depth errors it raised
  const renderSelect = async (values) => {
    const errors = jest.spyOn(console, 'error').mockImplementation(() => null);
    try {
      const {store} = renderWithProviders(<AweSelect id="select"/>, {preloadedState: stateWith(values)});
      await act(async () => {});
      return {
        loops: errors.mock.calls.map(call => String(call[0])).filter(m => /Maximum update depth/.test(m)),
        selected: store.getState().components.select.model.values.filter(v => v.selected).map(v => v.value)
      };
    } finally {
      errors.mockRestore();
    }
  };

  it('selects the first value of a non optional select with nothing selected, once', async () => {
    const {loops, selected} = await renderSelect([{label: 'One', value: '1'}, {label: 'Two', value: '2'}]);

    expect(loops).toEqual([]);
    expect(selected).toEqual(['1']);
  });

  it('selects a first value without value once, without looping until React error #185 (#1035)', async () => {
    const {loops, selected} = await renderSelect([{label: 'No printer', value: null}, {label: 'Two', value: '2'}]);

    expect(loops).toEqual([]);
    expect(selected).toEqual([null]);
  });

  it('keeps a selected row without value and does not loop (#1035)', async () => {
    const {loops, selected} = await renderSelect([{label: 'One', value: '1'}, {label: 'None', value: null, selected: true}]);

    expect(loops).toEqual([]);
    expect(selected).toEqual([null]);
  });
});
