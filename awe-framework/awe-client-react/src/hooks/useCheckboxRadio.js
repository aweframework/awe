import React, { useCallback, useMemo } from "react";
import { useDispatch, useSelector } from "react-redux";
import { useComponentState } from "./useComponentState";
import { useTranslation } from "react-i18next";
import { updateModelWithDependencies as updateThunk } from "../redux/thunks/components";
import { classNames, getModelValues } from "../utilities/components";
import { getIconCode, translateLabel } from "../utilities";
import useComponent from "./useComponent";

/**
 * useCheckboxRadio
 * Shared logic for checkbox/radio criteria components.
 * Provides helpers to read selection and to update selection depending on the control type.
 *
 * Usage:
 *   const { address, model, attributes, validationRules, getChecked, getValue, optionLabel, itemTemplate,
 *           onChangeCheckbox, onChangeButtonRadio, onChangeButtonCheckbox } = useCheckboxRadio(id);
 */
export default function useCheckboxRadio(id) {
  const dispatch = useDispatch();
  const { t } = useTranslation();
  const { address } = useComponent(id);
  const { model: storedModel, attributes = {}, validationRules = {} } = useComponentState(id);
  // A component without model has no values (#1033)
  const model = useMemo(() => ({ ...storedModel, values: getModelValues(storedModel) }), [storedModel]);
  const values = model.values;

  const getChecked = useCallback(() => values.filter(v => v.selected).length > 0, [values]);

  const getValue = useCallback(() => values.filter(item => item.selected).map(item => item.value), [values]);

  const onChangeCheckbox = useCallback((e) => {
    const checked = !!e.target?.checked;
    dispatch(updateThunk(address, {
      values: values.map(d => ({ ...d, selected: checked }))
    }));
  }, [dispatch, address, values]);

  const onChangeRadio = useCallback((e) => {
    const selectedValue = e.value ?? e.target?.value ?? values[0]?.value;
    if (selectedValue === undefined) return;
    dispatch(updateThunk(address, {
      selected: selectedValue
    }));
  }, [dispatch, address, values]);

  const onChangeButtonRadio = useCallback((e) => {
    const selectedValue = e.value;
    dispatch(updateThunk(address, {
      values: values.map(item => ({ ...item, selected: selectedValue === item.value }))
    }));
  }, [dispatch, address, values]);

  const onChangeButtonCheckbox = useCallback((e) => {
    const selectedValues = Array.isArray(e.value) ? e.value : [];
    dispatch(updateThunk(address, {
      values: values.map(item => ({ ...item, selected: selectedValues.includes(item.value) }))
    }));
  }, [dispatch, address, values]);

  // The label of an option for the button group: its accessible name, translated as the text of its template
  const optionLabel = useCallback((option) => option?.label ? translateLabel(option.label, t) : option?.label, [t]);

  const itemTemplate = useCallback((option) => {
    const { icon, label, style } = option || {};
    const { size } = attributes || {};
    const iconTemplate = getIconCode(icon);
    const labelTemplate = label ? <span>{translateLabel(label, t)}</span> : null;
    // awe-option-content: the icon and the label of the option, with the gap of an icon and its text
    return <span className={classNames("awe-option-content", { [`text-${size}`]: size, [`p-inputtext-${size}`]: size }, style)}>
      {iconTemplate}
      {labelTemplate}
    </span>;
  }, [attributes, t]);

  return useMemo(() => ({
    address,
    model,
    attributes,
    validationRules,
    getChecked,
    getValue,
    optionLabel,
    itemTemplate,
    onChangeCheckbox,
    onChangeRadio,
    onChangeButtonRadio,
    onChangeButtonCheckbox
  }), [
    address,
    model,
    attributes,
    validationRules,
    getChecked,
    getValue,
    optionLabel,
    itemTemplate,
    onChangeCheckbox,
    onChangeRadio,
    onChangeButtonRadio,
    onChangeButtonCheckbox]);
}
