import {useCallback, useEffect, useMemo} from "react";
import {shallowEqual, useDispatch, useSelector} from "react-redux";
import {createSelector} from "@reduxjs/toolkit";
import {getAllComponents} from "../redux/selectors/componentSelectors";
import {getInvalidValuesByPanel} from "../utilities/reveal";
import {updateModelWithDependencies as updateThunk} from "../redux/thunks/components";
import useComponent from "./useComponent";

/**
 * Shared hook to manage selectable values.
 * - Computes activeIndex from model.values
 * - Ensures a default selection (index 0) when there are values but none selected (configurable)
 * - Exposes a selectIndex helper to update selection
 *
 * Options:
 *  - multi: when true, supports multiple selection returning activeIndex as an array of selected indices
 *  - defaultFirst: when true (default), auto-selects the first item if none selected (applies to single-select mode)
 */
export function usePanelable(model = {values: []}, address, options = {}) {
  // Initialize as component
  useComponent(address.component);

  const { multi = false, defaultFirst = true } = options;
  const dispatch = useDispatch();
  const updateModelWithDependencies = useCallback((addr, payload) => dispatch(updateThunk(addr, payload)), [dispatch]);

  const values = useMemo(() => model.values || [], [model.values]);
  const activeIndex = useMemo(() => {
    if (multi) {
      return values.reduce((acc, item, idx) => (item.selected ? acc.concat(idx) : acc), []);
    }
    return values.findIndex(item => item.selected);
  }, [multi, values]);

  useEffect(() => {
    if (!multi && defaultFirst && (values || []).length > 0 && (activeIndex == null || activeIndex < 0)) {
      updateModelWithDependencies(address, {
        values: values.map((item, index) => ({...item, selected: index === 0}))
      });
    }
  }, [address, activeIndex, defaultFirst, multi, updateModelWithDependencies, values]);

  const selectIndex = useCallback((indexOrIndexes) => {
    if (multi) {
      const indexes = Array.isArray(indexOrIndexes) ? indexOrIndexes : [indexOrIndexes];
      updateModelWithDependencies(address, {
        values: values.map((item, idx) => ({...item, selected: indexes.includes(idx)}))
      });
    } else {
      const index = Array.isArray(indexOrIndexes) ? indexOrIndexes[0] : indexOrIndexes;
      updateModelWithDependencies(address, {
        values: values.map((item, idx) => ({...item, selected: idx === index}))
      });
    }
  }, [address, multi, updateModelWithDependencies, values]);

  return useMemo(() => ({values, activeIndex, selectIndex}),
    [values, activeIndex, selectIndex]);
}

const NO_INVALID_VALUES = [];

// One scan of the components for all the panels, only when the components change (#962)
const selectInvalidValuesByPanel = createSelector([getAllComponents], components => getInvalidValuesByPanel(components));

/**
 * Values of the options of a panel (tab, step, accordion item) that hold invalid fields. The values are compared one
 * by one, so the panel only renders again when the set of marked options changes, not on every change of the components.
 * @param {string} panelId Panel id
 * @return {string[]} Values with invalid fields
 */
export function useInvalidValues(panelId) {
  return useSelector(state => selectInvalidValuesByPanel(state)[panelId] || NO_INVALID_VALUES, shallowEqual);
}
