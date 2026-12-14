import React, {useCallback, useEffect} from "react";
import {InputText} from 'primereact/inputtext';
import {useTranslation} from "react-i18next";
import {useDispatch, useSelector} from "react-redux";
import {
  formatMessage,
  generateMessageAction,
  getContextPath,
  getIconCode,
  getRestUrl,
  getSizeString, translateLabel
} from "../utilities";
import {ProgressBar} from "primereact/progressbar";
import {Button} from "primereact/button";
import {FileUpload} from "primereact/fileupload";
import {classNames, UploadStatus} from "../utilities/components";
import useUpload from "../hooks/useUpload";
import PropTypes from "prop-types";
import {addActionsTop} from "../redux/actions/actions";
import {getFirstDefinedValue} from "../utilities/general";

const {INITIAL, UPLOADING, UPLOADED} = UploadStatus;

function ColumnUploader(props) {
  const { address, placeholder, readonly, data, attrs, style, destination } = props;
  const {style: cellStyle, value: cellValue} = data;
  const {readonly: cellReadonly, validationRules = {}, visible = true, error = null} = attrs;
  const {required: cellRequired} = validationRules;

  // Only the setting the component reads: any other change of the settings does not render it again
  const uploadMaxSize = useSelector(state => state.settings?.uploadMaxSize);
  const { t } = useTranslation();
  const dispatch = useDispatch();

  const upload = useUpload({ address, destination });
  const { status, setStatus, progress, setProgress, getInitialFileData, uploadFile, deleteFile } = upload;

  useEffect(() => {
    getInitialFileData(cellValue);
  // eslint-disable-next-line react-hooks/exhaustive-deps -- the file info is read once on mount; a later upload or delete sets the status itself
  }, []);

  const getValue = useCallback(() => {
    const {label, size, value} = data;
    return value ? `${label} (${getSizeString(size)})` : '';
  }, [data]);

  const onStartUpload = useCallback((e) => uploadFile(e), [uploadFile]);
  const onDelete = useCallback(() => deleteFile(cellValue), [deleteFile, cellValue]);
  const onProgress = useCallback((e) => {
    const {loaded, total} = e.originalEvent;
    if (total) setProgress(Math.floor(loaded / total * 100));
  }, [setProgress]);
  const onError = useCallback((e) => {
    dispatch(addActionsTop([generateMessageAction("error", translateLabel('ERROR_TITLE_FILE_UPLOAD', t), JSON.parse(e.xhr.response).message)]));
    setStatus(INITIAL);
  }, [dispatch, setStatus, t]);
  const onUpload = useCallback(() => setStatus(UPLOADED), [setStatus]);
  const classes = classNames("p-inputgroup", style, cellStyle, "column-editor", {"p-invalid": error}, {"hidden": !visible});

  return (
    <div className={classes}>
      <InputText
        className={classNames({"hidden": status === UPLOADING})}
        value={getValue()}
        placeholder={translateLabel(placeholder, t)}
        disabled={getFirstDefinedValue(cellReadonly, readonly, false)}
        readOnly={true}
        tooltip={formatMessage(error, t)}
        tooltipOptions={{position: "bottom", className: "validation-tooltip"}}
      />
      {status === UPLOADING && (
        <ProgressBar
          style={{width: "100%"}}
          className={"mt-2"}
          value={progress || 0}
        />
      )}
      <FileUpload
        auto
        className={classNames({"hidden": status !== INITIAL})}
        id={address.component}
        mode="basic"
        name="file"
        url={getContextPath() + getRestUrl("file", "upload")}
        maxFileSize={(uploadMaxSize || 0) * 1024 * 1024}
        onBeforeSend={onStartUpload}
        onProgress={onProgress}
        onError={onError}
        onUpload={onUpload}
        disabled={getFirstDefinedValue(cellReadonly, readonly, false)}
        withcredentials={"true"}
        chooseLabel={translateLabel("BUTTON_CHOOSE", t)}
        chooseOptions={{icon: getIconCode("lucide:upload", "p-button-icon p-button-icon-left")}}
      />
      <Button
        className={classNames("p-button-secondary", {"hidden": status !== UPLOADED})}
        type="button"
        icon={getIconCode("pi-times", "p-button-icon p-c")}
        label={""}
        onClick={onDelete}
        disabled={getFirstDefinedValue(cellReadonly, readonly, false)}
      />
    </div>
  );
}

ColumnUploader.propTypes = {
  address: PropTypes.object.isRequired,
  data: PropTypes.object.isRequired,
  attrs: PropTypes.object.isRequired,
  style: PropTypes.string,
  label: PropTypes.string,
  readonly: PropTypes.bool,
  placeholder: PropTypes.string,
  destination: PropTypes.string,
};

export default ColumnUploader;
