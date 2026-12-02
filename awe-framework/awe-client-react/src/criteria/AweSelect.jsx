import React, {useEffect} from "react";
import {criterionPlaceholder, requiredAria} from "../utilities/labels";
import {Dropdown} from "primereact/dropdown";
import {classNames} from "../utilities/components";
import AweCriterion from "./AweCriterion";
import {useSelect, selectItemTemplate, selectClearIcon} from "../hooks/useSelect";
import {CriterionSkeleton} from "../components/AweSkeleton";
import PropTypes from "prop-types";
import {dropdownPassThrough, selectValueTemplate} from "../utilities/testPassThrough";
import "./AweSelect.less";

function AweSelect(props) {

  const { id } = props;
  const {t, ref, address, model, attributes, validationRules, options, groupProps, selected, onChange} =
    useSelect({id, multiple: false});

  const {required, readonly, optional, size, error} = attributes;
  // A non optional select with no selected row selects its first one, as the AngularJS select: it checks the rows and
  // not the selected value, which is also null when the first row has no value, so it would select it forever (#1035)
  const hasSelection = model?.values?.some(v => v.selected) ?? false;
  useEffect(() => {
    if (optional === false && !hasSelection && model?.values?.length) {
      onChange({ value: model.values[0].value });
    }
  }, [optional, hasSelection, model?.values, onChange]);

  // If the criterion is not registered yet, return skeleton
  if (!address?.component) {
    return <CriterionSkeleton attributes={attributes}/>;
  }

  const classes = classNames({[`p-inputtext-${size}`]: size, "p-invalid": error });
  return <AweCriterion address={address} attributes={attributes} validationRules={validationRules}>
      <Dropdown
      ref={ref}
      id={id}
      value={selected}
      placeholder={criterionPlaceholder(attributes, validationRules, t, false)}
      onChange={onChange}
      required={required}
      disabled={readonly}
      className={classes}
      invalid={error}
      options={options}
      {...groupProps}
      itemTemplate={selectItemTemplate}
      showClear={optional}
      clearIcon={selectClearIcon}
      filter={(model?.values?.length ?? 0) > 5}
      filterBy="label"
      valueTemplate={selectValueTemplate}
      pt={{...dropdownPassThrough(id), input: requiredAria(attributes, validationRules)}}
    />
  </AweCriterion>;
}

AweSelect.propTypes = {
  id: PropTypes.string,
  style: PropTypes.string
};

export default AweSelect;
