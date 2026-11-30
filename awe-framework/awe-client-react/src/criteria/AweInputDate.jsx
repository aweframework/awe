import React, {useCallback, useRef} from "react";
import {criterionPlaceholder, requiredAria} from "../utilities/labels";
import {Calendar} from "primereact/calendar";
import {fromDate, toDate} from "../utilities/dates";
import useDateOptions from "../hooks/useDateOptions";
import {classNames} from "../utilities/components";
import {useDispatch, useSelector} from "react-redux";
import {useTranslation} from "react-i18next";
import {updateModelWithDependencies as updateThunk} from "../redux/thunks/components";
import AweCriterion from "./AweCriterion";
import useText from "../hooks/useText";
import PropTypes from "prop-types";
import useEnterKey from "../hooks/useEnterKey";
import {calendarPassThrough} from "../utilities/testPassThrough";
import {isEmpty} from "../utilities/general";

function AweInputDate(props) {
  const { id } = props;
  const dispatch = useDispatch();
  const { t } = useTranslation();
  // Only the setting the component reads: any other change of the settings does not render it again
  const settingsLanguage = useSelector(state => state.settings?.language);
  const { address, attributes, validationRules, value, onSubmit } = useText(id);

  const { format, language, calendarProps } = useDateOptions(attributes, value, settingsLanguage);

  const clearedText = useRef(false);
  const updateValue = useCallback((fixed) => {
    dispatch(updateThunk(address, { values: [{ value: fixed, label: fixed, selected: true }] }));
  }, [dispatch, address]);

  const onChange = useCallback((e) => {
    const newDate = e?.value ?? e?.target?.value ?? null;
    // The calendar reports null for every partial or cleared text: as AngularJS does, the value only changes with a
    // full date while typing, and an empty field is written when it is left (see onBlur)
    const typing = e?.originalEvent?.type === "input";
    clearedText.current = typing && !e.originalEvent.target?.value;
    if (newDate === null && typing) {
      return;
    }
    updateValue(fromDate(newDate, format, language) || "");
  }, [updateValue, format, language]);

  // The calendar repaints the text of the value before onBlur, so the cleared text is remembered from onChange.
  // A cleared date is written when the field is left or the screen is submitted, so it never filters by the old date
  const commitCleared = useCallback(() => {
    if (clearedText.current && !isEmpty(value)) {
      updateValue("");
    }
    clearedText.current = false;
  }, [updateValue, value]);

  const onKeyDown = useEnterKey((event) => {
    commitCleared();
    onSubmit?.(event);
  });

  const {required, readonly, size, error } = attributes;
  const classes = classNames({ [`p-inputtext-${size}`]: size, "p-invalid": error });

  return (
    <AweCriterion address={address} attributes={attributes} validationRules={validationRules}>
      <Calendar
        id={address?.component}
        value={toDate(value, format, language)}
        className={classes}
        placeholder={criterionPlaceholder(attributes, validationRules, t)}
        onChange={onChange}
        onBlur={commitCleared}
        required={required}
        disabled={readonly}
        locale={settingsLanguage}
        pt={calendarPassThrough(address?.component, onKeyDown, undefined, requiredAria(attributes, validationRules))}
        showButtonBar
        {...calendarProps}
      />
    </AweCriterion>
  );
}

AweInputDate.propTypes = {
  id: PropTypes.string,
};

export default AweInputDate;
