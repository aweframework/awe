import {DEFAULT_SETTINGS} from "../../../src/redux/actions/settings";
import React from "react";
import {renderWithProviders} from "../test-utils";
import {cleanup} from "@testing-library/react";
import AweSuggest from "../../../src/criteria/AweSuggest";
import AweSuggestMultiple from "../../../src/criteria/AweSuggestMultiple";
import AweInputText from "../../../src/criteria/AweInputText";
import AweSelect from "../../../src/criteria/AweSelect";
import AweSelectMultiple from "../../../src/criteria/AweSelectMultiple";
import AweButtonCheckbox from "../../../src/criteria/AweButtonCheckbox";
import AweButtonRadio from "../../../src/criteria/AweButtonRadio";
import AwePicklist from "../../../src/criteria/AwePicklist";
import AweInputFilteredDate from "../../../src/criteria/AweInputFilteredDate";

// A criterion whose component has no model (or a model without values) renders empty instead of taking the screen
// to the error page (#1033)
describe('awe-react-client/test/js/criteria/CriterionWithoutModelTest.jsx', () => {

  afterEach(cleanup);

  const stateWith = (id, type, model) => ({
    settings: DEFAULT_SETTINGS,
    components: {
      [id]: {
        address: {component: id, view: 'report'},
        ...(model === undefined ? {} : {model}),
        attributes: {component: type, readonly: false},
        validationRules: {required: false},
        specificAttributes: {sort: []}
      }
    }
  });

  const criteria = [
    ["text", AweInputText],
    ["suggest", AweSuggest],
    ["suggest-multiple", AweSuggestMultiple],
    ["select", AweSelect],
    ["select-multiple", AweSelectMultiple],
    ["button-checkbox", AweButtonCheckbox],
    ["button-radio", AweButtonRadio],
    ["picklist", AwePicklist],
    ["filtered-calendar", AweInputFilteredDate]
  ];

  it.each(criteria)('renders a %s without model', (type, Criterion) => {
    const {container} = renderWithProviders(<Criterion id="criterion"/>, {preloadedState: stateWith("criterion", type)});

    expect(container.firstChild).not.toBeNull();
  });

  it.each(criteria)('renders a %s with a model without values', (type, Criterion) => {
    const {container} = renderWithProviders(<Criterion id="criterion"/>, {preloadedState: stateWith("criterion", type, {})});

    expect(container.firstChild).not.toBeNull();
  });

  it.each(criteria)('renders a %s whose model values are not a list', (type, Criterion) => {
    const {container} = renderWithProviders(<Criterion id="criterion"/>,
      {preloadedState: stateWith("criterion", type, {values: null})});

    expect(container.firstChild).not.toBeNull();
  });
});
