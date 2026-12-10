import {validateComponent, validateRow} from "../../../../src/redux/reducers/validation";
import {parseValidationRules} from "../../../../src/utilities/components";

import {isEmpty} from "../../../../src/utilities/general";
import ComponentRegistry from "../../../../src/redux/registry/ComponentRegistry";

function launchTest(state, validation, values, expected) {
  let validationRules = parseValidationRules(validation, state.components.component.address);
  let components = Object.entries({
    ...state.components,
    component: {
      ...state.components.component,
      validationRules
    }
  }).reduce((components, [key, component]) => ({...components, [key]: key in values ? {...component, model: {values: isEmpty(values[key]) ? [] : [{value: values[key], selected: true}]}}: component}), {});
  //console.info("Initial components: \n" + JSON.stringify(components, undefined, 2));
  //console.info("Validation: " + validation);
  let result = validateComponent(components, components.component, state.settings);
  //console.info("Result: \n" + JSON.stringify(result, undefined, 2));

  // A null expectation is a rule that passes: the component has no error
  if (expected === null) {
    expect(result.component.attributes.error || null).toBeNull();
  }
  Object.entries(expected || {}).forEach(([key, value]) => {
    expect((result.component.attributes.error || {})[key]).toEqual(value);
  });
}

describe('awe-react-client/test/js/redux/reducers/validationTest.jsx', function() {
  let state;
  let stateWithGroup;

  // Mock module
  beforeEach(function() {
    ComponentRegistry.clearAll();
    state = {
      settings: {
        activeDependencies: true,
        lala: "asasdad",
        passwordPattern: "^[a-z]+$"
      },
      components: {
        'component': {
          address: {component: 'component', view: 'base'},
          attributes: {}
        },
        'component2': {
          address: {component: 'component2', view: 'base'},
          attributes: {},
          model: {values: [{selected: true, value: "tutu"}]}
        },
        'tutu': {
          address: {component: 'tutu', view: 'base'},
          attributes: {},
          model: {values: [{selected: true, value: "lalala"}]}
        }
      }
    };

    stateWithGroup = {
      settings: {
        activeDependencies: true,
        lala: "asasdad",
        passwordPattern: "^[a-z]+$"
      },
      components: {
        'component': {
          address: {component: 'component', view: 'base'},
          attributes: { group: 'test' }
        },
        'component2': {
          address: {component: 'component2', view: 'base'},
          attributes: { group: 'test' },
          model: {values: [{selected: true, value: "tutu"}]}
        },
        'component3': {
          address: {component: 'component3', view: 'base'},
          attributes: { group: 'test' },
          model: {values: [{selected: true, value: "lalala"}]}
        }
      }
    };
  });

  /**
   * Test a validation
   * @param validation Validation
   * @param value Value to add
   * @param expected Expected result
   */
  function testValidation(validation, value, expected) {
    launchTest(state, validation, {component: value}, expected);
  }

  /**
   * Test a validation with groups
   * @param validation Validation
   * @param values Value to add
   * @param expected Expected result
   */
  function testGroupValidation(validation, values, expected) {
    launchTest(stateWithGroup, validation, values, expected);
  }

  // Require validation
  it('should launch a require validation OK', function() {
    testValidation("required", "test", null);
  });

  // Require validation failed
  it('should launch a require validation KO', function() {
    testValidation("{required:{value: true}}", "", { message: 'VALIDATOR_MESSAGE_REQUIRED' });
  });

  // Require validation group
  it('should launch a group require validation OK', function() {
    testGroupValidation("required", {component: null}, true, null);
  });

  // Require validation group
  it('should launch a group require validation KO', function() {
    testGroupValidation("{required: {value: true}}", {component: null, component2: null, component3: null}, { message: "VALIDATOR_MESSAGE_REQUIRED" } );
  });

  // Require validation multiple
  it('should launch a multiple require validation OK', function() {
    testValidation("required", ["tutu", "lala"], null);
  });

  // Require validation group
  it('should launch a multiple require validation KO', function() {
    testValidation("{required: {value: true}}", [], { message: "VALIDATOR_MESSAGE_REQUIRED" } );
  });

  // Text validation
  it('should launch a text validation OK', function() {
    testValidation("text", "asda", null);
  });

  // Text validation
  it('should launch a text validation KO', function() {
    testValidation("{text: {message: \"Naaaah, no es igual\"}}", "45225", { message: 'Naaaah, no es igual' });
  });

  // Text with spaces validation
  it('should launch a text with spaces validation OK', function() {
    testValidation("textWithSpaces", "asda as dtr", null);
  });

  // Text with spaces validation
  it('should launch a text with spaces validation KO', function() {
    testValidation("{textWithSpaces: {message: \"Naaaah, {value1} no tiene espacios\"}}", "asda", { message: 'Naaaah, {value1} no tiene espacios' });
  });

  // Number validation
  it('should launch a number validation OK', function() {
    testValidation("number", "123.12", null);
  });

  // Number validation
  it('should launch a number validation KO', function() {
    testValidation("{number: {message: \"Naaaah, no es numerico\"}}", "as33sd", { message: 'Naaaah, no es numerico' });
  });

  // Integer validation
  it('should launch a integer validation OK', function() {
    testValidation("integer", "1232", null);
  });

  // Integer validation
  it('should launch a integer validation KO', function() {
    testValidation("{integer: {message: \"Naaaah, no es entero\"}}", "1232.21", { message: 'Naaaah, no es entero' });
  });

  // Digits validation
  it('should launch a digits validation OK', function() {
    testValidation("digits", "071232", null);
  });

  // Digits validation
  it('should launch a digits validation KO', function() {
    testValidation("{digits: {message: \"Naaaah, no son solo digitos\"}}", "1232.21", { message: 'Naaaah, no son solo digitos' });
  });

  describe('component registry', function() {
    it('should validate component and store error as delta when registry is enabled', function() {
      const baseComponent = {
        address: {component: 'comp', view: 'base'},
        attributes: {id: 'comp'},
        validationRules: {required: {value: true}},
        model: {values: []}
      };
      ComponentRegistry.register('comp', baseComponent);

      const registryState = {
        settings: {},
        components: {comp: {}}
      };

      const next = validateComponent(registryState.components, baseComponent, registryState.settings);
      expect(next.comp.attributes.error.message).toBe('VALIDATOR_MESSAGE_REQUIRED');
    });

    it('should validate grid row and store row attrs as delta when registry is enabled', function() {
      const baseGrid = {
        address: {component: 'grid', view: 'base'},
        attributes: {
          id: 'id',
          columnModel: [{name: 'col1', component: 'text', validationRules: {required: {value: true}}}]
        },
        model: {values: [{id: '1', col1: ''}]}
      };
      ComponentRegistry.register('grid', baseGrid);

      const registryState = {
        settings: {},
        components: {grid: {}}
      };

      const next = validateRow(registryState.components, {component: 'grid', view: 'base', row: '1'}, registryState.settings);
      expect(next.grid.model.values[0].$attrs.col1.error.message).toBe('VALIDATOR_MESSAGE_REQUIRED');
    });
  });

  describe('radio columns', function() {
    const options = {values: [{value: 'A', label: 'A'}, {value: 'B', label: 'B'}]};
    const radioColumns = [
      {name: 'name', component: 'text'},
      {name: 'choice', component: 'radio', model: options, validationRules: {required: {value: true}}},
      {name: 'mode', component: 'button-radio', model: options, validationRules: {required: {value: true}}}
    ];
    const radioGrid = (values) => ({
      grid: {
        address: {component: 'grid', view: 'base'},
        attributes: {id: 'id', columnModel: radioColumns},
        model: {values}
      }
    });
    const error = (state, column) => state.grid.model.values[0].$attrs?.[column]?.error?.message ?? null;

    it('should flag a row without choice when the column is required', function() {
      const result = validateRow(radioGrid([{id: '1', choice: {value: null}, mode: {value: null}}]), {component: 'grid', view: 'base', row: '1'}, {});

      expect(error(result, 'choice')).toBe('VALIDATOR_MESSAGE_REQUIRED');
      expect(error(result, 'mode')).toBe('VALIDATOR_MESSAGE_REQUIRED');
    });

    it('should flag a row where the choice is missing from the data', function() {
      const result = validateRow(radioGrid([{id: '1'}]), {component: 'grid', view: 'base', row: '1'}, {});

      expect(error(result, 'choice')).toBe('VALIDATOR_MESSAGE_REQUIRED');
    });

    it('should accept a row with a choice', function() {
      const result = validateRow(radioGrid([{id: '1', choice: {value: 'B', label: 'B'}, mode: {value: 'A'}}]), {component: 'grid', view: 'base', row: '1'}, {});

      expect(error(result, 'choice')).toBeNull();
      expect(error(result, 'mode')).toBeNull();
    });
  });

  describe('maxRepeat', function() {
    const repeatGrid = (codes, rule = {value: 2}) => ({
      grid: {
        address: {component: 'grid', view: 'base'},
        attributes: {id: 'id', columnModel: [{name: 'code', component: 'text', validationRules: {maxRepeat: rule}}]},
        model: {values: codes.map((code, index) => ({id: String(index + 1), code: {value: code}}))}
      }
    });
    const check = (codes, row, rule) => {
      const result = validateRow(repeatGrid(codes, rule), {component: 'grid', view: 'base', row}, {});
      return result.grid.model.values[Number(row) - 1].$attrs.code.error;
    };

    it('should accept a value repeated up to the limit in its column', function() {
      expect(check(['A', 'A', 'B'], '1')).toBeNull();
    });

    it('should flag a value repeated more times than the limit', function() {
      const error = check(['A', 'A', 'A', 'B'], '1');
      expect(error.message).toBe('VALIDATOR_MESSAGE_MAX_REPEAT');
      expect(error.values.value2).toBe(2);
    });

    it('should count only the rows of the column that have the same value', function() {
      expect(check(['A', 'A', 'A', 'B'], '4')).toBeNull();
    });

    it('should accept a limit written as a number', function() {
      expect(check(['A', 'A'], '1', 1).message).toBe('VALIDATOR_MESSAGE_MAX_REPEAT');
    });

    it('should count the repeated empty values, as AngularJS does', function() {
      expect(check(['', '', ''], '1').message).toBe('VALIDATOR_MESSAGE_MAX_REPEAT');
      expect(check(['', 'A', 'B'], '1')).toBeNull();
    });

    it('should use its own message', function() {
      expect(check(['A', 'A'], '1', {value: 1, message: 'MY_MESSAGE'}).message).toBe('MY_MESSAGE');
    });

    it('should read a limit written as a string', function() {
      expect(check(['A', 'A', 'A'], '1', {value: '2'}).message).toBe('VALIDATOR_MESSAGE_MAX_REPEAT');
      expect(check(['A', 'A'], '1', {value: '2'})).toBeNull();
    });

    it('should skip the rule when the limit is empty', function() {
      expect(check(['A', 'A', 'A'], '1', {value: ''})).toBeNull();
    });

    it('should flag every value when the limit is not a number, as AngularJS does', function() {
      expect(check(['A', 'B'], '1', {value: 'abc'}).message).toBe('VALIDATOR_MESSAGE_MAX_REPEAT');
    });

    it('should compare the values strictly, with no coercion, case or trimming', function() {
      expect(check([1, '1', 1], '1')).toBeNull();
      expect(check(['A', 'a', 'A '], '1', 1)).toBeNull();
      expect(check([1, 1, 1], '1').message).toBe('VALIDATOR_MESSAGE_MAX_REPEAT');
    });

    it('should never flag the cells with several values, as AngularJS compares their arrays by reference', function() {
      const multiple = (...selected) => selected.map(value => ({value, label: value, selected: true}));
      const grid = {
        grid: {
          address: {component: 'grid', view: 'base'},
          attributes: {id: 'id', columnModel: [{name: 'code', component: 'select-multiple', validationRules: {maxRepeat: 1}}]},
          model: {values: [{id: '1', code: multiple('A', 'B')}, {id: '2', code: multiple('A', 'B')}]}
        }
      };
      const result = validateRow(grid, {component: 'grid', view: 'base', row: '1'}, {});
      expect(result.grid.model.values[0].$attrs.code.error).toBeNull();
    });

    it('should validate only the row that changes, leaving the other rows as they are', function() {
      const staleError = {message: 'VALIDATOR_MESSAGE_MAX_REPEAT', values: {value1: 3, value2: 2}};
      const state = repeatGrid(['A', 'A', 'A']);
      state.grid.model.values[0] = {...state.grid.model.values[0], $attrs: {code: {error: staleError}}};
      const result = validateRow(state, {component: 'grid', view: 'base', row: '3'}, {});
      expect(result.grid.model.values[0].$attrs.code.error).toBe(staleError);
      expect(result.grid.model.values[1].$attrs).toBeUndefined();
      expect(result.grid.model.values[2].$attrs.code.error.message).toBe('VALIDATOR_MESSAGE_MAX_REPEAT');
    });
  });

  it('validates a component whose rules come from the frozen registry base without mutating them', function() {
    const validationRules = parseValidationRules("{required:{value: true}}", {component: 'component', view: 'base'});
    ComponentRegistry.register('component', {...state.components.component, validationRules});
    const base = ComponentRegistry.get('component');

    const result = validateComponent({}, {...base, model: {values: []}}, state.settings);

    expect(result.component.attributes.error.message).toBe('VALIDATOR_MESSAGE_REQUIRED');
    expect(base.validationRules).toEqual(validationRules);
  });

  // Email validation
  it('should launch a email validation OK', function() {
    testValidation("email", "test@awe.com", null);
  });

  // Email validation
  it('should launch a email validation KO', function() {
    testValidation("{email: {message: \"Naaaah, {value1} no es válido\"}}", "tutu@alal@aea.qwq", { message: 'Naaaah, {value1} no es válido' });
  });

  // Date validation
  it('should launch a date validation OK', function() {
    testValidation("date", "21/01/2018", null);
  });

  // Date validation
  it('should launch a date validation KO', function() {
    testValidation("{date: {message: \"Naaaah, {value1} no es válido\"}}", "29/02/2019", { message: 'Naaaah, {value1} no es válido' });
  });

  // Date validation
  it('should launch a date validation KO (bad formatted)', function() {
    testValidation("{date: {message: \"Naaaah, {value1} no es válido\"}}", "29-02-2019", { message: 'Naaaah, {value1} no es válido' });
  });

  // Time validation
  it('should launch a time validation OK', function() {
    testValidation("time", "23:11:02", null);
  });

  // Time validation
  it('should launch a time validation KO', function() {
    testValidation("{time: {message: \"Naaaah, {value1} no es válido\"}}", "25:11:02", { message: 'Naaaah, {value1} no es válido' });
  });

  // Equal validation
  it('should launch an equal validation OK', function() {
    testValidation("{eq: {criterion: \"tutu\"}}", "lalala", null);
  });

  // Equal validation
  it('should launch an equal validation KO', function() {
    testValidation("{eq: {criterion: \"tutu\", message: \"Naaaah, no es igual\"}}", "asda",{ message: 'Naaaah, no es igual' });
  });

  // NE validation
  it('should launch a ne validation OK', function() {
    testValidation("{ne: {setting: \"lala\"}}", "asda", null);
  });

  // NE validation
  it('should launch a ne validation KO', function() {
    testValidation("{ne: {criterion: \"tutu\", message: \"Naaaah, no es igual\"}}", "lalala", { message: 'Naaaah, no es igual' });
  });

  // LT validation
  it('should launch a lt validation OK', function() {
    testValidation("{lt: {value: \"12\"}}", "11", null);
  });

  // LT validation
  it('should launch a lt validation OK because the second parameter is null', function() {
    testValidation("{lt: {otros: \"0\"}}", "123", null);
  });

  // LT validation
  it('should launch a lt validation KO', function() {
    testValidation("{lt: {value: \"11\"}}", "11", { message: 'VALIDATOR_MESSAGE_LESS_THAN' });
  });

  // LE validation
  it('should launch a le validation OK', function() {
    testValidation("{le: {value: \"12/10/2009\", type: \"date\"}}", "11/10/2009", null);
  });

  // Relational rules against an empty criterion are skipped, as AngularJS does (#1006)
  it.each(["lt", "le", "gt", "ge"])('should skip a %s validation when the compared criterion is empty', function(rule) {
    launchTest({...state, components: {...state.components, tutu: {...state.components.tutu, model: {values: []}}}},
      `{${rule}: {criterion: "tutu", type: "date"}}`, {component: "11/10/2009"}, null);
  });

  it('should skip a range validation when one of its limits is empty', function() {
    testValidation("{range: {from: {value: \"10/10/2009\"}, to: {value: \"\"}, type: \"date\"}}", "11/10/2009", null);
  });

  // LE validation
  it('should launch a le validation OK because the second parameter is null', function() {
    testValidation("{le: {value: \"\", type: \"date\"}}", "11/10/2009", null);
  });

  // LE validation
  it('should launch a le validation KO', function() {
    testValidation("{le: {value: \"12/09/2009\", type: \"date\"}}", "11/10/2009", { message: 'VALIDATOR_MESSAGE_LESS_OR_EQUAL' });
  });

  // GT validation
  it('should launch a gt validation OK', function() {
    testValidation("{gt: {value: \"12\", type: \"integer\"}}", "13", null);
  });

  // GT validation
  it('should launch a gt validation OK because the second parameter is null', function() {
    testValidation("{gt: {otros: \"0\", type: \"integer\"}}", "123", null);
  });

  // GT validation
  it('should launch a gt validation KO', function() {
    testValidation("{gt: {value: \"11\", type: \"float\"}}", "11", { message: 'VALIDATOR_MESSAGE_GREATER_THAN' });
  });

  // GE validation
  it('should launch a ge validation OK', function() {
    testValidation("{ge: {value: \"10/10/2008\", type: \"date\"}}", "11/10/2009", null);
  });

  // GE validation
  it('should launch a ge validation OK because the second parameter is null', function() {
    testValidation("{ge: {value: \"\", type: \"float\"}}", "112.12",null);
  });

  // GE validation
  it('should launch a ge validation KO', function() {
    testValidation("{ge: {value: \"10/11/2011\", type: \"date\"}}", "11/10/2009",  { message: 'VALIDATOR_MESSAGE_GREATER_OR_EQUAL' });
  });

  // MOD validation
  it('should launch a mod validation OK', function() {
    testValidation("{mod: {value: \"2\", type: \"integer\"}}", "6",  null);
  });

  // MOD validation
  it('should launch a mod validation OK because the second parameter is null', function() {
    testValidation("{mod: {value: null, type: \"integer\"}}", "6", null);
  });

  // MOD validation
  it('should launch a mod validation KO', function() {
    testValidation("{mod: {value: \"2\", type: \"integer\"}}", "5", { message: 'VALIDATOR_MESSAGE_DIVISIBLE_BY' });
  });

  // RANGE validation
  it('should launch a range validation OK', function() {
    testValidation("{range: {from: {value: 2}, to: {value: 7}, type: \"integer\"}}", "6", null);
  });

  // RANGE validation
  it('should launch a range validation KO', function() {
    testValidation("{range: {from: {value: \"2\"}, to: {value: 4}, type: \"integer\"}}", "5", { message: 'VALIDATOR_MESSAGE_RANGE' });
  });

  // Date RANGE validation
  it('should launch a date range validation OK', function() {
    testValidation("{range: {from: {value: \"25/08/2015\"}, to: {value: \"01/11/2016\"}, type: \"date\"}}", "23/10/2016", null);
  });

  // Date RANGE validation
  it('should launch a date range validation OK because one value is empty', function() {
    testValidation("{range: {from: {value: \"25/08/2015\"}, to: {other: \"01/11/2016\"}, type: \"date\"}}", "23/10/2016", null);
  });

  // Date RANGE validation
  it('should launch a date range validation KO', function() {
    testValidation("{range: {from: {value: \"25/08/2015\"}, to: {value: \"01/11/2016\"}, type: \"date\"}}", "26/11/2014",  { message: 'VALIDATOR_MESSAGE_RANGE' });
  });

  // Equal length validation
  it('should launch a equal length validation OK', function() {
    testValidation("{equallength: {value: 10}}", "23/10/2016",null);
  });

  // Equal length validation
  it('should launch a equal length validation OK because one value is empty', function() {
    testValidation("{equallength: {other: null}}", "23/10/2016",null);
  });

  // Equal length validation
  it('should launch a equal length validation KO', function() {
    testValidation("{equallength: {value: 8}}", "26/11/2014",{ message: 'VALIDATOR_MESSAGE_EQUAL_LENGTH' });
  });

  // Maxlength validation
  it('should launch a maxlength validation OK', function() {
    testValidation("{maxlength: {value: 10}}", "23/10/2016", null);
  });

  // Maxlength validation
  it('should launch a maxlength validation OK because one value is empty', function() {
    testValidation("{maxlength: {other: null}}", "23/10/2016", null);
  });

  // Maxlength validation
  it('should launch a maxlength validation KO', function() {
    testValidation("{maxlength: {value: 8}}", "26/11/2014", { message: 'VALIDATOR_MESSAGE_MAXLENGTH' });
  });

  // Minlength validation
  it('should launch a minlength validation OK', function() {
    testValidation("{minlength: {value: 8}}", "23/10/2016", null);
  });

  // Minlength validation
  it('should launch a minlength validation OK because one value is empty', function() {
    testValidation("{minlength: {other: null}}", "23/10/2016", null);
  });

  // Minlength validation
  it('should launch a minlength validation KO', function() {
    testValidation("{minlength: {value: 11}}", "26/11/2014", { message: 'VALIDATOR_MESSAGE_MINLENGTH' });
  });

  // Length rules skip an empty optional value, as AngularJS does (#942)
  it.each([
    ["{number: true, minlength: 6, maxlength: 6}", ""],
    ["{minlength: 6}", null],
    ["{minlength: 6}", "   "],
    ["{equallength: 6}", ""]
  ])('should skip %s on the empty value %p', function(validation, value) {
    const validationRules = parseValidationRules(validation, state.components.component.address);
    const component = {...state.components.component, validationRules, model: {values: [{value, selected: true}]}};
    const result = validateComponent({...state.components, component}, component, state.settings);
    expect(result.component.attributes.error).toBeNull();
  });

  // Length rules measure the text of the value: numbers by their digits, arrays joined by commas
  it.each([
    ["{minlength: 6}", 12345, "VALIDATOR_MESSAGE_MINLENGTH"],
    ["{maxlength: 4}", 12345, "VALIDATOR_MESSAGE_MAXLENGTH"],
    ["{equallength: 5}", 12345, undefined],
    ["{maxlength: 4}", ["ab", "cd"], "VALIDATOR_MESSAGE_MAXLENGTH"],
    ["{equallength: 5}", ["ab", "cd"], undefined],
    ["{minlength: 5}", true, "VALIDATOR_MESSAGE_MINLENGTH"]
  ])('should measure %s on the value %p', function(validation, value, message) {
    const validationRules = parseValidationRules(validation, state.components.component.address);
    const component = {...state.components.component, validationRules, model: {values: [{value, selected: true}]}};
    const result = validateComponent({...state.components, component}, component, state.settings);
    expect(result.component.attributes.error?.message).toEqual(message);
  });

  // Pattern validation
  it('should launch a pattern validation OK', function() {
    testValidation("{pattern: {value: \"^[a-z]+$\"}}", "aadrsasa", null);
  });

  // Pattern validation
  it('should launch a password pattern validation OK', function() {
    testValidation("{pattern:{settings:\"passwordPattern\"}}", "aadrsasa", null);
  });

  // Pattern validation
  it('should launch a pattern validation KO', function() {
    testValidation("{pattern:{value: \"^[a-z]+$\"}}", "aEDaxsa", { message: 'VALIDATOR_MESSAGE_PATTERN' });
  });

  // Check at least validation
  it('should launch a checkAtLeast validation OK', function() {
    testGroupValidation("{checkAtLeast: {value: \"2\"}}", {component: null}, null);
  });

  // Check at least validation
  it('should launch a checkAtLeast validation OK because second parameter is not a number', function() {
    testGroupValidation("{checkAtLeast: {value: null}}", {component: null}, null);
  });

  // Check at least validation
  it('should launch a checkAtLeast validation KO', function() {
    testGroupValidation("{checkAtLeast: {value: \"2\"}}", {component: null, component2: null, component3: "tutu"}, { message: 'VALIDATOR_MESSAGE_CHECK_AT_LEAST' });
  });

  // Invalid validation
  it('should launch a invalid validation not active', function() {
    testValidation("invalid", "test", {message: ""});
  });

  // Invalid validation
  it('should launch a invalid validation active', function() {
    testValidation("{invalid: {message: \"Invalid validation for {value1}\"}}", "test", {message: "Invalid validation for {value1}"});
  });

  describe('date range', function() {
    const validateRange = (values, validationRules = {}) => {
      const component = {
        address: {component: 'range', view: 'base'},
        attributes: {component: 'date-range'},
        model: {values: values.map(value => ({value, selected: true}))},
        validationRules
      };
      return validateComponent({range: component}, component, state.settings).range.attributes.error;
    };

    it('accepts a range whose end is not before its start', function() {
      expect(validateRange(["01/01/2026", "31/01/2026"])).toBeNull();
    });

    it('accepts a range with the same day as start and end', function() {
      expect(validateRange(["15/01/2026", "15/01/2026"])).toBeNull();
    });

    it('accepts a range with an open end', function() {
      expect([validateRange(["", "31/01/2026"]), validateRange(["01/01/2026", ""]), validateRange(["", ""])]).toEqual([null, null, null]);
    });

    it('rejects a range whose end is before its start', function() {
      expect(validateRange(["15/01/2026", "14/01/2026"])).toEqual(expect.objectContaining({message: "VALIDATOR_MESSAGE_DATE_RANGE"}));
    });

    it('requires both dates when the criterion is required', function() {
      const required = {required: {value: true}};
      expect(validateRange(["", "31/01/2026"], required)).toEqual(expect.objectContaining({message: "VALIDATOR_MESSAGE_REQUIRED"}));
      expect(validateRange(["01/01/2026", "31/01/2026"], required)).toBeNull();
    });

    describe('compared with another criterion', function() {
      const validateAgainst = (values, validationRules) => {
        const range = {
          address: {component: 'range', view: 'base'},
          attributes: {component: 'date-range'},
          model: {values: values.map(value => ({value, selected: true}))},
          validationRules
        };
        const limit = {
          address: {component: 'limit', view: 'base'},
          attributes: {component: 'date'},
          model: {values: [{value: "05/12/2026", selected: true}]}
        };
        return validateComponent({range, limit}, range, state.settings).range.attributes.error;
      };

      it('checks the end date with le', function() {
        const le = {le: {criterion: 'limit', type: 'date'}};
        expect(validateAgainst(["01/12/2026", "08/12/2026"], le)).toEqual(expect.objectContaining({message: "VALIDATOR_MESSAGE_LESS_OR_EQUAL"}));
        expect(validateAgainst(["01/12/2026", "05/12/2026"], le)).toBeNull();
      });

      it('checks the start date with ge, even with an open end', function() {
        const ge = {ge: {criterion: 'limit', type: 'date'}};
        expect(validateAgainst(["01/12/2026", "08/12/2026"], ge)).toEqual(expect.objectContaining({message: "VALIDATOR_MESSAGE_GREATER_OR_EQUAL"}));
        expect(validateAgainst(["01/12/2026", ""], ge)).toEqual(expect.objectContaining({message: "VALIDATOR_MESSAGE_GREATER_OR_EQUAL"}));
        expect(validateAgainst(["05/12/2026", "08/12/2026"], ge)).toBeNull();
      });
    });
  });
});
