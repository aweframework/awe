import {getModelValues} from "../../../src/utilities/components";

// The values of a component model are read the same way everywhere: a missing model is an empty list (#1033)
describe('awe-react-client/test/js/utilities/modelValuesTest.js', () => {

  it('returns the values of the model', () => {
    const values = [{label: 'A', value: 'a', selected: true}];

    expect(getModelValues({values})).toBe(values);
  });

  it.each([
    ["no model", undefined],
    ["a null model", null],
    ["a model without values", {}],
    ["a model whose values are not a list", {values: null}]
  ])('returns an empty list for %s', (_, model) => {
    expect(getModelValues(model)).toEqual([]);
  });

  it('returns the same empty list every time, so it can be an effect dependency', () => {
    expect(getModelValues(undefined)).toBe(getModelValues({}));
  });
});
